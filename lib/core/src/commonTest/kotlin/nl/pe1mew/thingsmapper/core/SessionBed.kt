// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.MemoryStorage
import nl.pe1mew.thingsmapper.testing.ScriptedLink
import nl.pe1mew.thingsmapper.testing.ScriptedPositionSource
import nl.pe1mew.thingsmapper.testing.VirtualClock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** An adapter whose messages are the uplinks themselves. */
internal class FakeAdapter(
    override val type: NetworkServerType = NetworkServerType.TTS_V3,
) : UplinkAdapter {
    private val results = mutableListOf<ParseResult>()

    fun message(
        device: String?,
        result: ParseResult,
        receivedAt: EpochNanos,
    ): RawMessage {
        results += result
        return RawMessage(device, "${results.lastIndex}".encodeToByteArray(), receivedAt)
    }

    override fun topics(profile: Profile): List<String> = profile.deviceIds

    override fun deviceOf(raw: RawMessage): String? = raw.topic

    override fun parse(
        raw: RawMessage,
        profile: Profile,
    ): ParseResult = results[raw.payload.decodeToString().toInt()]
}

internal class FakeUploads : UploadControl {
    var wakes = 0

    /** Ends at once unless a test does something else. */
    var underWay: suspend (limit: Duration) -> Unit = {}

    /** How many wakes there had been when a session started. */
    val sessions = mutableListOf<Int>()

    override fun sessionStarted() {
        sessions += wakes
    }

    override fun wake() {
        wakes++
    }

    override suspend fun <T> pause(
        limit: Duration,
        block: suspend () -> T,
    ): T {
        underWay(limit)
        return block()
    }
}

/** A controller with all it needs, in the virtual time of a test. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class SessionBed(
    private val scope: TestScope,
    /** Another receiver than [source]. */
    receiver: ((Clock, CoroutineScope) -> PositionSource)? = null,
) {
    val clock = VirtualClock(scope.testScheduler)
    val memory = MemoryStorage(clock)
    val stores = memory.stores
    val source = ScriptedPositionSource()
    val uploads = FakeUploads()
    val diagnostics = Diagnostics(stores.events, clock)
    var settings = SessionSettings()
    val position =
        CurrentPosition(
            listOf(receiver?.invoke(clock, scope.backgroundScope) ?: source),
            clock,
            scope.backgroundScope,
        ) { settings.position }
    val controller =
        SessionController(
            SessionServices(
                stores.run { SessionStores(sessions, measurements, fixes, outbox, profiles) },
                position,
                uploads,
                diagnostics,
                clock,
            ) { settings },
            scope.backgroundScope,
        )
    val events = mutableListOf<SessionEvent>()
    val states = mutableListOf<SessionState>()
    val session = session()
    val profile = Profile(ProfileId("p1"), "TTN", NetworkServerType.TTS_V3, "host", 8883, deviceIds = listOf("node-1"))
    var link = ScriptedLink()
    val adapter = FakeAdapter()

    init {
        scope.backgroundScope.launch { controller.events.collect { events += it } }
        scope.backgroundScope.launch { controller.state.collect { states += it } }
        scope.runCurrent()
    }

    fun binding(
        id: String = "b1",
        profile: Profile = this.profile,
        link: LinkPort = this.link,
        adapter: UplinkAdapter = this.adapter,
        target: TargetId = TargetId.CUSTOM,
    ) = Binding(
        BindingId(id),
        profile,
        link,
        LinkConfig(profile.host, profile.port, profile.tls, adapter.topics(profile)),
        Secret("secret"),
        adapter,
    ) { measurement, _ -> listOf(OutboxItem(measurement.id, target, OutboxState.PENDING, start)) }

    suspend fun start(vararg bindings: Binding = arrayOf(binding())) {
        bindings.forEach { stores.profiles.save(it.profile) }
        check(controller.start(session, bindings.toList()))
        scope.runCurrent()
    }

    /** An uplink that the network received at [seconds] and that arrives now. */
    fun receive(
        seconds: Double?,
        fCnt: Long? = null,
        device: String = "node-1",
        receptions: List<Reception> = listOf(reception(-90.0)),
        nodePosition: NodePosition = NodePosition.Missing(NoPositionReason.NOT_DECODED),
    ) {
        val received = seconds?.let(::at)
        val uplink =
            uplink(receptions, nodePosition, received)
                .copy(fCnt = fCnt, time = received ?: clock.time, device = DeviceIds("app", device, null))
        deliver(ParseResult.Parsed(uplink), device)
    }

    fun deliver(
        result: ParseResult,
        device: String? = "node-1",
    ) {
        link.deliver(adapter.message(device, result, clock.now()))
        scope.runCurrent()
    }

    /** A fix that is measured and arrives now; the app moves 0.001 degree north in a second. */
    fun fix(accuracyM: Double? = 4.0) {
        val seconds = (clock.time - start).inWholeMilliseconds / 1000.0
        source.fixes.tryEmit(fix(seconds, accuracyM, lat = 52.0 + seconds / 1000).copy(speed = 0.0, bearing = 0.0))
        scope.runCurrent()
    }

    /** Lets time pass with a fix every second, the first one now. */
    fun move(seconds: Int) {
        repeat(seconds) {
            fix()
            pass(1.seconds)
        }
    }

    fun pass(time: Duration) {
        scope.testScheduler.advanceTimeBy(time)
        scope.runCurrent()
    }

    suspend fun stored(session: SessionId = this.session.id): List<Measurement> =
        stores.measurements.measurements(session).toList()

    suspend fun items(session: SessionId = this.session.id): Map<OutboxState, Long> =
        stores.sessions
            .summary(session)
            .first()
            ?.uploads
            .orEmpty()
            .values
            .flatMap { it.entries }
            .groupBy({ it.key }, { it.value })
            .mapValues { it.value.sum() }

    suspend fun sessionRow(): Session =
        stores.sessions
            .sessions()
            .first()
            .single { it.id == session.id }

    suspend fun storedProfile(): Profile =
        stores.profiles
            .profiles()
            .first()
            .single()

    suspend fun log(): List<String> =
        stores.events
            .events()
            .first()
            .map { "${it.kind} ${it.message}" }
}

internal fun onBed(
    receiver: ((Clock, CoroutineScope) -> PositionSource)? = null,
    test: suspend SessionBed.() -> Unit,
): TestResult = runTest { SessionBed(this, receiver).test() }

internal val aMoment: Duration = 100.milliseconds
