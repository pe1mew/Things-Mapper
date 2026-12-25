// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import nl.pe1mew.thingsmapper.core.AppInfo
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.DisplaySettings
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.InstallationId
import nl.pe1mew.thingsmapper.core.InstallationIdStore
import nl.pe1mew.thingsmapper.core.InterruptedSession
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.MapperDevice
import nl.pe1mew.thingsmapper.core.MapperNetwork
import nl.pe1mew.thingsmapper.core.MapperStores
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.Recovery
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.SessionStores
import nl.pe1mew.thingsmapper.core.SourceStatus
import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.core.Theme
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import nl.pe1mew.thingsmapper.testing.MemorySettings
import nl.pe1mew.thingsmapper.testing.MemoryStorage
import nl.pe1mew.thingsmapper.testing.ScriptedConnectivity
import nl.pe1mew.thingsmapper.testing.ScriptedHttp
import nl.pe1mew.thingsmapper.testing.ScriptedNetwork
import nl.pe1mew.thingsmapper.testing.ScriptedReceivers
import nl.pe1mew.thingsmapper.testing.ScriptedTransport
import nl.pe1mew.thingsmapper.testing.TestClock
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The main screen on a real [Mapper], whose servers and receivers are stand-ins. */
@OptIn(ExperimentalTestApi::class)
class HomeTest {
    private val clock = TestClock()
    private val stores = MemoryStorage(clock).stores
    private val settings = MemorySettings()
    private val network = ScriptedNetwork()
    private val receivers = ScriptedReceivers()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val secrets = MemorySecrets()
    private val installation =
        object : InstallationIdStore {
            override suspend fun get() = InstallationId("id-1")
        }
    private val app =
        Mapper(
            AppInfo("1.0", "linux", "Debian 12", EpochNanos(0)),
            listOf(network, receivers),
            MapperStores(
                stores.run { SessionStores(sessions, measurements, fixes, outbox, profiles) },
                stores.targets,
                stores.events,
            ),
            MapperNetwork(ScriptedTransport(), ScriptedHttp(), ScriptedConnectivity()),
            MapperDevice(settings, secrets, installation, clock),
            scope,
        )
    private val profile =
        Profile(
            ProfileId("p1"),
            "Van",
            NetworkServerType.TTS_V3,
            "host",
            8883,
            deviceIds = listOf("node-1"),
            secretRef = SecretRef("key"),
        )
    private val nothing = Recovery(emptyList(), 0)

    @AfterTest
    fun end() = scope.cancel()

    private fun prepare() =
        runBlocking {
            stores.profiles.save(profile)
            secrets.put(SecretRef("key"), Secret("a-long-key"))
            settings.set(ReceiverSettings.source, "position-fake")
            settings.set(ReceiverSettings.port, "/dev/one")
        }

    private fun onHome(
        report: StartReport = StartReport(nothing),
        isKiosk: Boolean = false,
        test: ComposeUiTest.() -> Unit,
    ) = inLanguage("en") {
        runComposeUiTest {
            setContent {
                ThingsMapperApp(app, report, isDark = false, Modifier.size(800.dp, 480.dp), isKiosk)
            }
            test()
        }
    }

    private fun ComposeUiTest.await(text: String) = waitUntil(timeoutMillis = LONG) { has(text) }

    private fun ComposeUiTest.has(text: String) =
        onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.awaitBar(text: String) =
        waitUntil(timeoutMillis = LONG) {
            onAllNodes(hasContentDescription(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
        }

    private fun ComposeUiTest.awaitReceiver(status: SourceStatus) =
        waitUntil(timeoutMillis = LONG) { receivers.sources[ReceiverPort("/dev/one")]?.status?.value == status }

    @Test
    fun startsAndStopsASession() {
        prepare()
        onHome {
            awaitBar("Van, ready")
            onNodeWithText("Start").performClick()
            await("Stop")
            awaitBar("Van, connected")
            onNodeWithText("Sessions").performClick()
            await("Mapping · ")
            onNodeWithText("Drive").performClick()
            val link = network.links.single()
            val gate = CompletableDeferred<Unit>()
            link.beforeDisconnect = { gate.await() }
            onNodeWithText("Stop").performClick()
            await("Stopping")
            onNodeWithText("Stopping").assertIsNotEnabled()
            gate.complete(Unit)
            await("Start")
        }
    }

    @Test
    fun saysWhatComesFirst() =
        onHome {
            await("Add a profile to start mapping")
            awaitBar("no profile")
            runBlocking { stores.profiles.save(profile.copy(deviceIds = emptyList())) }
            await("Choose your node")
            prepare()
            waitUntil(timeoutMillis = LONG) { !has("Choose your node") }
            runBlocking { secrets.delete(SecretRef("key")) }
            onNodeWithText("Start").performClick()
            await("The key of this profile is missing")
            prepare()
            onNodeWithText("Start").performClick()
            await("Stop")
            onAllNodesWithText("The key of this profile is missing").assertCountEquals(0)
        }

    @Test
    fun nothingIsMissingWhileASessionRuns() {
        val running = SessionState.Running(exampleSession())
        for (refused in StartProblem.entries) assertNull(missing(running, null, refused))
        assertEquals(StartProblem.NO_SECRET, missing(SessionState.Idle(), profile, StartProblem.NO_SECRET))
        assertNull(missing(SessionState.Idle(), profile, StartProblem.NO_PROFILE))
    }

    @Test
    fun anErrorStaysUntilItIsClosed() {
        prepare()
        onHome {
            awaitBar("Van, ready")
            onNodeWithText("Start").performClick()
            await("Stop")
            network.links
                .single()
                .state.value = LinkState.Failed(LinkError.NotAuthorised)
            await("Mapping stopped: the server refused the key.")
            awaitBar("Van, error")
            onNodeWithText("Start").assertExists()
            onNodeWithContentDescription("Close").performClick()
            waitUntil(timeoutMillis = LONG) { !has("Mapping stopped") }
            awaitBar("Van, ready")
        }
    }

    @Test
    fun theReceiverWorksForTheMapAndNotForNodesWithGps() {
        prepare()
        onHome {
            awaitReceiver(SourceStatus.Running)
            awaitBar("Position, searching")
            val own = profile.withMode("node-1", NodeMode(PositionMode.NODE, setByUser = true))
            runBlocking { stores.profiles.save(own) }
            awaitBar("Position, node")
            awaitReceiver(SourceStatus.Stopped)
        }
    }

    @Test
    fun tellsWhatTheShellFound() {
        prepare()
        val report =
            StartReport(nothing, listOf(StartNotice.PlainSecrets, StartNotice.FileProblems(listOf("line 3: host"))))
        onHome(report) {
            await("line 3: host")
            onNodeWithText("1 of 2").assertExists()
            onNodeWithContentDescription("Close").performClick()
            await("Keys are stored in a file")
            onNodeWithContentDescription("Close").performClick()
            waitUntil(timeoutMillis = LONG) {
                !has("Keys are stored") &&
                    settings.observe(AppSettings.knowsPlainSecrets).value
            }
        }
    }

    private val interrupted =
        Recovery(
            listOf(
                InterruptedSession(SessionId("s1"), EpochNanos(1_790_000_000_000_000_000), 2),
                InterruptedSession(SessionId("s2"), EpochNanos(1_790_003_600_000_000_000), 40),
            ),
            0,
        )

    @Test
    fun tellsOfAnInterruptionButNotOnTheKiosk() {
        onHome(StartReport(interrupted)) {
            await("Mapping was interrupted at")
            await("Points that are still being sent: 42")
        }
        onHome(StartReport(interrupted), isKiosk = true) {
            await("Add a profile")
            onAllNodesWithText("Mapping was interrupted", substring = true).assertCountEquals(0)
        }
    }

    @Test
    fun theTimeOfAnInterruptionIsThatOfTheLastSession() {
        val banner = interruptedBanner(interrupted, TimeZone.of("Europe/Amsterdam"))
        assertEquals(listOf(Phrase.Verbatim("17:13")), (banner?.title as Phrase.Known).args)
        assertNull(interruptedBanner(nothing))
        val sent = interrupted.copy(sessions = interrupted.sessions.map { it.copy(waiting = 0) })
        assertNull(interruptedBanner(sent)?.text)
    }

    @Test
    fun theThemeOfTheSettingsWins() {
        runBlocking { settings.set(DisplaySettings.theme, Theme.DARK) }
        onHome {
            await("Add a profile")
            val picture = onRoot().captureToImage().toPixelMap()
            assertEquals(Colours.DARK.surface, picture[10, picture.height / 2])
        }
    }

    private companion object {
        const val LONG = 5000L
    }
}
