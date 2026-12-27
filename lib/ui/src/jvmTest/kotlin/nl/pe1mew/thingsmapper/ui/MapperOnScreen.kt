// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.AppInfo
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.FixedValues
import nl.pe1mew.thingsmapper.core.GatewayLocation
import nl.pe1mew.thingsmapper.core.InstallationId
import nl.pe1mew.thingsmapper.core.InstallationIdStore
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.MapperDevice
import nl.pe1mew.thingsmapper.core.MapperNetwork
import nl.pe1mew.thingsmapper.core.MapperStores
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.OnboardingStep
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.ParsedUplink
import nl.pe1mew.thingsmapper.core.PayloadFormat
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.Recovery
import nl.pe1mew.thingsmapper.core.ReportFile
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SessionStores
import nl.pe1mew.thingsmapper.core.SourceStatus
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.TileAnswer
import nl.pe1mew.thingsmapper.core.TilePort
import nl.pe1mew.thingsmapper.core.TileValidators
import nl.pe1mew.thingsmapper.core.error
import nl.pe1mew.thingsmapper.format.chirpstack.chirpStackV4Fields
import nl.pe1mew.thingsmapper.format.tts.ttsV3Fields
import nl.pe1mew.thingsmapper.map.TileStore
import nl.pe1mew.thingsmapper.testing.EXAMPLE_START
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import nl.pe1mew.thingsmapper.testing.MemorySettings
import nl.pe1mew.thingsmapper.testing.MemoryStorage
import nl.pe1mew.thingsmapper.testing.ScriptedCertificates
import nl.pe1mew.thingsmapper.testing.ScriptedConnectivity
import nl.pe1mew.thingsmapper.testing.ScriptedCue
import nl.pe1mew.thingsmapper.testing.ScriptedHttp
import nl.pe1mew.thingsmapper.testing.ScriptedNetwork
import nl.pe1mew.thingsmapper.testing.ScriptedReceivers
import nl.pe1mew.thingsmapper.testing.ScriptedTarget
import nl.pe1mew.thingsmapper.testing.ScriptedTransport
import nl.pe1mew.thingsmapper.testing.exampleReception
import nl.pe1mew.thingsmapper.ui.resources.copy
import nl.pe1mew.thingsmapper.ui.resources.events
import nl.pe1mew.thingsmapper.ui.resources.source
import java.io.File
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.time.TimeSource

/** The whole application on the screen, on a real [Mapper], whose servers and receivers are stand-ins. */
@OptIn(ExperimentalTestApi::class)
abstract class MapperOnScreen {
    /** The tiles of the map wait for time to pass. */
    protected val clock =
        object : Clock {
            private val mark = TimeSource.Monotonic.markNow()

            override fun now() = EXAMPLE_START + mark.elapsedNow()

            override fun monotonicNanos() = mark.elapsedNow().inWholeNanoseconds
        }

    /** *Back* of the phone; the window of the desktop turns *Escape* into it. */
    protected val back = DirectNavigationEventInput()
    protected val stores = MemoryStorage(clock).stores
    protected val settings = MemorySettings()
    protected val network = ScriptedNetwork(ttsV3Fields)
    protected val broker = ScriptedNetwork(chirpStackV4Fields)
    protected val receivers = ScriptedReceivers()

    /** Of a phone. */
    protected open val cue: ScriptedCue? = null

    /** The sources of the position that a phone has. */
    protected open val ofThePhone: List<ScriptedReceivers> = emptyList()

    /** Of a phone; a computer asks its user nothing. */
    protected var rights: PhoneRights? = null
    protected var camera: CodeCamera? = null
    protected var platform = "linux"

    /** Then the app begins with its steps; otherwise they were done long ago. */
    protected var isFirstStart = false

    /** The window, for a test that hides it. */
    protected var owner: LifecycleOwner? = null
    protected val secrets = MemorySecrets()

    /** Its own, never the one of whoever runs the tests. */
    protected var copied: String? = null
    private val clipboard =
        object : Clipboard {
            @Deprecated("not used")
            override val nativeClipboard get() = error("not used")

            override suspend fun getClipEntry() = copied?.let(::plainText)

            override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                copied = clipEntry?.words()
            }
        }
    protected val visited: MutableList<String> = Collections.synchronizedList(mutableListOf())
    private val browser =
        object : UriHandler {
            override fun openUri(uri: String) {
                visited += uri
            }
        }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The file that the user chooses next, and what the app has written. */
    protected var chosen: ChosenFile? = null
    protected var result = SaveResult.SAVED
    protected val written: MutableList<Triple<String, String, Boolean>> = Collections.synchronizedList(mutableListOf())
    protected val packed: MutableList<Pair<String, List<ReportFile>>> = Collections.synchronizedList(mutableListOf())

    /** Of a phone: what went to other apps, the text or the names of the files in it. */
    protected open val canShare = false
    protected var isOffered = true
    protected val shared: MutableList<Pair<String, String>> = Collections.synchronizedList(mutableListOf())
    private val sharer =
        object : FileSharing {
            override suspend fun share(
                name: String,
                text: String,
            ) = isOffered.also { if (it) shared += name to text }

            override suspend fun sharePacked(
                name: String,
                files: List<ReportFile>,
            ) = share(name, files.joinToString { it.name })
        }
    private val files =
        object : UserFiles {
            override val sharing get() = sharer.takeIf { canShare }

            override suspend fun open() = chosen

            override suspend fun save(
                name: String,
                text: String,
                isPrivate: Boolean,
            ) = result.also { if (it == SaveResult.SAVED) written += Triple(name, text, isPrivate) }

            override suspend fun savePacked(
                name: String,
                files: List<ReportFile>,
            ) = result.also { if (it == SaveResult.SAVED) packed += name to files }
        }
    private val installation =
        object : InstallationIdStore {
            override suspend fun get() = InstallationId("id-1")
        }

    /** What the owner of the computer has set, to fill in before the first use of [app]. */
    protected val fixed = FixedValues()
    protected val http = ScriptedHttp()
    private val targets =
        listOf(
            ScriptedTarget(TargetId.TTNMAPPER, "NS_TTS_V3://"),
            ScriptedTarget(TargetId.CUSTOM),
            ScriptedTarget(TargetId.CUSTOM, "NS_TTS_V3://", PayloadFormat.TTS_UPLINK),
        )
    protected val app by lazy {
        Mapper(
            AppInfo("1.0", platform, "Debian 12", EpochNanos(0)),
            listOf(network, broker, receivers) + ofThePhone + targets,
            MapperStores(
                stores.run { SessionStores(sessions, measurements, fixes, outbox, profiles) },
                stores.targets,
                stores.events,
            ),
            MapperNetwork(ScriptedTransport(), http, ScriptedConnectivity(), ScriptedCertificates),
            MapperDevice(fixed.over(settings), fixed.over(secrets), installation, clock),
            scope,
        )
    }
    private val nothing = Recovery(emptyList(), 0)

    /** Which tiles the map asked for; it gets none. */
    protected val asked: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val tiles =
        object : TilePort {
            override suspend fun get(
                url: String,
                validators: TileValidators,
            ): TileAnswer {
                asked += url
                return TileAnswer.Refused(NOT_FOUND)
            }
        }
    protected val supplyFolder: File = createTempDirectory("tiles").toFile()
    protected val supply = TileSupply(tiles, TileStore(supplyFolder.path, 1_000_000))

    @AfterTest
    fun end() {
        scope.cancel()
        supplyFolder.deleteRecursively()
    }

    protected fun prepare(profile: Profile = van) =
        runBlocking {
            stores.profiles.save(profile)
            secrets.put(SecretRef("key"), Secret("a-long-key"))
            settings.set(ReceiverSettings.source, "position-fake")
            settings.set(ReceiverSettings.port, "/dev/one")
        }

    protected fun onScreen(
        report: StartReport = StartReport(nothing),
        isKiosk: Boolean = false,
        size: DpSize = DpSize(800.dp, 480.dp),
        isDark: Boolean = false,
        test: ComposeUiTest.() -> Unit,
    ) = inLanguage("en") {
        if (!isFirstStart) runBlocking { settings.set(AppSettings.onboarding, OnboardingStep.DONE) }
        runComposeUiTest {
            val system = SystemParts(files = files.takeUnless { isKiosk }, rights = rights, camera = camera, cue = cue)
            val shell =
                Shell(app, report, supply, isKiosk, system)
            setContent {
                val dispatcher = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
                DisposableEffect(dispatcher) {
                    dispatcher.addInput(back)
                    onDispose { dispatcher.removeInput(back) }
                }
                val window = owner ?: LocalLifecycleOwner.current
                CompositionLocalProvider(
                    LocalLifecycleOwner provides window,
                    LocalClipboard provides clipboard,
                    LocalUriHandler provides browser,
                ) {
                    ThingsMapperApp(shell, isDark, Modifier.size(size))
                }
            }
            test()
        }
    }

    protected fun ComposeUiTest.await(text: String) = waitUntil(timeoutMillis = LONG) { has(text) }

    protected fun ComposeUiTest.has(text: String) =
        onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    /** Scrolls to it where that can be done. */
    protected fun SemanticsNodeInteraction.inSight() =
        apply {
            val around = generateSequence(fetchSemanticsNode()) { it.parent }
            if (around.any { SemanticsActions.ScrollBy in it.config }) performScrollTo()
        }

    protected fun ComposeUiTest.awaitNode(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        waitUntil(matcher.description, LONG) { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        return onNode(matcher).inSight()
    }

    protected fun ComposeUiTest.click(text: String) = awaitNode(hasText(text)).performClick()

    protected fun ComposeUiTest.awaitGone(text: String) = waitUntil(timeoutMillis = LONG) { !has(text) }

    /** Scrolls to it on a page that makes only what is in sight. */
    protected fun ComposeUiTest.awaitRow(text: String) =
        waitUntil(text, LONG) {
            val list = onNode(hasScrollToIndexAction())
            has(text) || runCatching { list.performScrollToNode(hasText(text, substring = true)) }.isSuccess
        }

    protected fun ComposeUiTest.isNamed(name: String) =
        onAllNodes(hasContentDescription(name, substring = true)).fetchSemanticsNodes().isNotEmpty()

    protected fun ComposeUiTest.awaitNamed(name: String) = waitUntil(timeoutMillis = LONG) { isNamed(name) }

    protected fun ComposeUiTest.press(name: String) = onNodeWithContentDescription(name).performClick()

    protected fun ComposeUiTest.awaitReceiver(status: SourceStatus) =
        waitUntil(timeoutMillis = LONG) { receivers.sources[ReceiverPort("/dev/one")]?.status?.value == status }

    protected var count = 0L

    protected fun ComposeUiTest.drive(lat: Double = 52.0) {
        awaitReceiver(SourceStatus.Running)
        val receiver = receivers.sources.getValue(ReceiverPort("/dev/one"))
        val fix = Fix(clock.now(), lat, 5.0, PositionLabel.NMEA, accuracyM = 4.0, satellites = 11)
        waitUntil(timeoutMillis = LONG) { receiver.fixes.subscriptionCount.value > 0 }
        receiver.fixes.tryEmit(fix)
        awaitNamed("4 m")
    }

    /** Received with a green level, 100 m from the car. */
    protected fun heard(gateway: String = "gw-1") =
        exampleReception(gateway).copy(rssi = Dbm(-112.0), snr = Db(7.5), location = GatewayLocation(52.001, 5.001))

    protected fun ComposeUiTest.receive(
        reception: Reception = heard(),
        number: Long = ++count,
        networkId: String = "NS_TTS_V3://ttn@000013",
        nodePosition: NodePosition = NodePosition.Missing(NoPositionReason.NOT_DECODED),
    ) {
        waitUntil(timeoutMillis = LONG) { network.links.isNotEmpty() }
        val uplink =
            ParsedUplink(
                DeviceIds("app", "node-1", null),
                clock.now(),
                clock.now(),
                RadioParams(),
                listOf(reception),
                nodePosition,
                fCnt = number,
                networkId = networkId,
            )
        val message = network.adapter.message("node-1", ParseResult.Parsed(uplink), clock.now())
        network.links.last().deliver(message)
    }

    protected companion object {
        const val LONG = 5000L
        private const val NOT_FOUND = 404
    }
}

internal val van =
    Profile(
        ProfileId("p1"),
        "Van",
        NetworkServerType.TTS_V3,
        "host",
        8883,
        deviceIds = listOf("node-1"),
        secretRef = SecretRef("key"),
    )

/** When [node] sends its position itself. */
internal fun Profile.withOwnPosition(node: String): Profile =
    withMode(node, NodeMode(PositionMode.NODE, setByUser = true))
