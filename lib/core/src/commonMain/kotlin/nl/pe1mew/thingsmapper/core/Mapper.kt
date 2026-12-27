// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** What is missing before a session can start (FDS-2.1). */
public enum class StartProblem {
    NO_PROFILE,
    NO_NODE,

    /** This build has no module for such a profile. */
    NOT_IN_BUILD,
    NO_SECRET,
    NO_POSITION_SOURCE,
}

public class MapperStores(
    public val session: SessionStores,
    public val targets: TargetStateStore,
    public val events: EventStore,
)

public class MapperNetwork(
    public val mqtt: LinkTransport,
    public val http: HttpPort,
    public val connectivity: Connectivity,
    public val certificates: CertificateReader,
)

/** What the device keeps of the user, and its clock. */
public class MapperDevice(
    public val settings: SettingsStore,
    public val secrets: SecretStore,
    public val installation: InstallationIdStore,
    public val clock: Clock,
    /** Learns every secret that the app uses, and so keeps it out of the log and the diagnostics. */
    public val redactor: Redactor = Redactor(),
)

/** The newest [measurement], and when it arrived on the clock that never jumps. */
public class LastPacket internal constructor(
    public val measurement: Measurement,
    internal val arrivedAt: Long,
) {
    internal fun with(change: SessionEvent.Changed) = LastPacket(change.measurement, arrivedAt)
}

/**
 * The application without its screens: made once by each shell out of what the platform offers and the [modules] of
 * its build (TDS-10.1). Nothing runs before [open]. Everything lives in [scope].
 */
public class Mapper(
    public val app: AppInfo,
    modules: List<InterfaceModule>,
    public val stores: MapperStores,
    private val network: MapperNetwork,
    private val device: MapperDevice,
    scope: CoroutineScope,
) {
    private val deps = InterfaceDeps(device.clock, network.mqtt, app.builtAt)
    private val networks = modules.filterIsInstance<NetworkSourceModule>()

    /** The kinds of receivers of this build, to choose the source of the position from (FDS-4.1). */
    public val receivers: List<PositionSourceModule> = modules.filterIsInstance<PositionSourceModule>()

    /** What is read from it or put into it stays out of the log and the diagnostics. */
    public val secrets: SecretStore = device.redactor.watch(device.secrets)
    private val starting = Mutex()

    public val clock: Clock = device.clock
    public val settings: SettingsStore = device.settings

    /** Read only: nothing in the app can reset it (FDS §3.8). */
    public val installation: InstallationIdStore = device.installation
    public val endpoint: CustomEndpoint = CustomEndpoint(settings, secrets)
    public val diagnostics: Diagnostics = Diagnostics(stores.events, clock, device.redactor::clean)
    public val position: CurrentPosition =
        CurrentPosition(listOf(ChosenSource(settings, receivers, scope, ::source)), clock, scope) {
            MappingSettings.read(settings).position
        }

    /** For the map alone, while it is looked at: about where the user is, as long as [position] searches. */
    public val approximate: Flow<Fix?> = approximatePosition(settings, receivers, position.state, deps)
    private val rules =
        UploadRules(
            modules.filterIsInstance<UploadTargetModule>().map { it.port },
            settings,
            stores.session.profiles,
            endpoint,
        )
    public val uploads: UploadWorkers =
        UploadWorkers(
            UploadServices(stores.session, stores.targets, network.http, network.connectivity, diagnostics, clock),
            rules,
            scope,
        )
    public val choices: UploadChoices =
        UploadChoices(rules, settings, stores.session.profiles, stores.session.outbox, uploads)
    public val sessions: SessionController =
        SessionController(
            SessionServices(stores.session, position, uploads, diagnostics, clock) { MappingSettings.read(settings) },
            scope,
        )

    public val profiles: ProfileService =
        ProfileService(networks.map { it.fields }, stores.session.profiles, secrets, settings, choices, sessions)

    private val mutableLast = MutableStateFlow<LastPacket?>(null)

    /** The newest uplink, also after its session. */
    public val last: StateFlow<LastPacket?> = mutableLast.asStateFlow()

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            sessions.events.collect { event ->
                when (event) {
                    is SessionEvent.Stored -> {
                        mutableLast.value = LastPacket(event.measurement, clock.monotonicNanos())
                    }

                    is SessionEvent.Changed -> {
                        mutableLast.update { if (it?.measurement?.id == event.measurement.id) it.with(event) else it }
                    }

                    is SessionEvent.SendsPosition, is SessionEvent.Moved -> {}
                }
            }
        }
    }

    /** The one of the settings (FDS-1.6), or the first when that one is gone; null without any. */
    public val activeProfile: Flow<Profile?> =
        combine(stores.session.profiles.profiles(), settings.observe(AppSettings.activeProfile)) { profiles, active ->
            profiles.find { it.id.value == active } ?: profiles.firstOrNull()
        }.distinctUntilChanged()

    /** What goes wrong in the session, for the banners and the sounds (FDS-11). */
    public val alerts: AlertWatch =
        AlertWatch(sessions, last, activeProfile, position, AlertTools(diagnostics, clock, scope))

    /** What the nodes with GPS send (FDS-4.6). */
    public val hints: NodeHints = NodeHints(sessions, stores.session.profiles, scope)

    /** For the editing of one profile. */
    public fun linking(): ProfileLinking = ProfileLinking(networks, network, deps, device.redactor)

    /** How long ago the [packet] arrived. */
    public fun ageOf(packet: LastPacket): Duration = (clock.monotonicNanos() - packet.arrivedAt).nanoseconds

    /** Puts in order what an interruption has left (FDS-2.5), and starts the uploads. Before everything else. */
    public suspend fun open(): Recovery {
        // Before anything can read it (FDS §3.8)
        installation.get()
        settings.chooseOwnReceiver(receivers)
        val recovery = recover()
        recovery.sessions.forEach {
            diagnostics.record(EventType.INTERRUPTED, "${it.session.value}, ${it.waiting} uploads wait")
        }
        uploads.start()
        return recovery
    }

    /** Every interruption is told once. */
    private suspend fun recover(): Recovery {
        val step =
            with(stores.session) {
                SessionRecovery(sessions, measurements, fixes, outbox, rules, MappingSettings.read(settings).position)
            }
        val repaired = step.run(rules.targets)
        val told = SessionId(settings.observe(AppSettings.toldInterruption).value)
        val inOrder = step.endedInOrder(repaired.sessions.map { it.session }.toSet() + told)
        val all = repaired.sessions + listOfNotNull(inOrder)
        all.lastOrNull()?.let { settings.set(AppSettings.toldInterruption, it.session.value) }
        return repaired.copy(sessions = all)
    }

    /** *Start*: a session with the active profile. Null when one runs then, or what is missing. */
    public suspend fun start(): StartProblem? =
        starting.withLock {
            val state = sessions.state.value
            val isFree = state is SessionState.Idle || state is SessionState.Error
            if (isFree) startNow(activeProfile.first()) else null
        }

    private suspend fun startNow(profile: Profile?): StartProblem? {
        if (profile == null) return StartProblem.NO_PROFILE
        val module = networks.find { it.adapter.type == profile.type }
        val secret = profile.secretRef?.let { secrets.get(it) }
        val problem =
            when {
                !profile.allNodes && profile.deviceIds.isEmpty() -> StartProblem.NO_NODE
                module == null -> StartProblem.NOT_IN_BUILD
                secret == null && module.needsSecret -> StartProblem.NO_SECRET
                profile.usesAppPosition && !hasSource() -> StartProblem.NO_POSITION_SOURCE
                else -> null
            }
        if (problem == null && module != null) {
            val binding = module.bind(BindingId("1"), profile, secret ?: Secret(""), rules, deps)
            sessions.start(session(profile), listOf(binding))
        }
        return problem
    }

    private val NetworkSourceModule.needsSecret get() = fields[ProfileField.SECRET]?.required == true

    private fun hasSource() = settings.sourceChoice(receivers) != null

    private fun source(choice: SourceChoice): PositionSource =
        when (choice) {
            is SourceChoice.Fixed -> ManualSource(choice.position, clock)
            is SourceChoice.Receiver -> receivers.first { it.id.value == choice.module }.source(choice.port, deps)
        }

    @OptIn(ExperimentalUuidApi::class)
    private suspend fun session(profile: Profile): Session {
        val installation = installation.get()
        return Session(
            id = SessionId(Uuid.random().toString()),
            profileId = profile.id,
            profileName = profile.name,
            installationId = installation,
            platform = app.platform,
            appVersion = app.version,
            userAgent = app.userAgent,
            startedAt = clock.now(),
            experimentName = experiment(installation),
        )
    }

    /** For this session only, unless the owner of the device has set it for all (REQ-F-046). */
    private suspend fun experiment(installation: InstallationId): String? {
        if (!settings.observe(MappingSettings.isExperiment).value) return null
        if (!settings.isFixed(MappingSettings.isExperiment)) settings.set(MappingSettings.isExperiment, false)
        return settings.observe(MappingSettings.experimentName).value.ifBlank { defaultExperimentName(installation) }
    }
}
