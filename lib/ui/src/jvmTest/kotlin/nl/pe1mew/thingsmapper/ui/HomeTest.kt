// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.DisplaySettings
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.InterruptedSession
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Recovery
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.SourceStatus
import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.core.Theme
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Start, stop, indicators and banners on the main screen. */
@OptIn(ExperimentalTestApi::class)
class HomeTest : MapperOnScreen() {
    private val profile = van
    private val nothing = Recovery(emptyList(), 0)

    @Test
    fun startsAndStopsASession() {
        prepare()
        onScreen {
            awaitNamed("Van, ready")
            press("Start")
            awaitNamed("Stop")
            awaitNamed("Van, connected")
            onNodeWithText("Sessions").performClick()
            await("Mapping · ")
            onNodeWithText("Drive").performClick()
            val link = network.links.single()
            val gate = CompletableDeferred<Unit>()
            link.beforeDisconnect = { gate.await() }
            onNodeWithText("Stop").performClick()
            await("Stopping")
            onNodeWithText("Stopping").assertIsNotEnabled()
            onNodeWithText("Map").performClick()
            onNodeWithContentDescription("Stopping").assertIsNotEnabled()
            gate.complete(Unit)
            awaitNamed("Start")
        }
    }

    @Test
    fun saysWhatComesFirst() =
        onScreen {
            await("Add a profile to start mapping")
            awaitNamed("no profile")
            runBlocking { stores.profiles.save(profile.copy(deviceIds = emptyList())) }
            await("Choose your node")
            prepare()
            waitUntil(timeoutMillis = LONG) { !has("Choose your node") }
            runBlocking { secrets.delete(SecretRef("key")) }
            press("Start")
            await("The key of this profile is missing")
            prepare()
            press("Start")
            awaitNamed("Stop")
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
        onScreen {
            awaitNamed("Van, ready")
            press("Start")
            awaitNamed("Stop")
            network.links
                .single()
                .state.value = LinkState.Failed(LinkError.NotAuthorised)
            await("Mapping stopped: the server refused the key.")
            awaitNamed("Van, error")
            onNodeWithContentDescription("Start").assertExists()
            press("Close")
            waitUntil(timeoutMillis = LONG) { !has("Mapping stopped") }
            awaitNamed("Van, ready")
        }
    }

    /** The figures stay after an error, and the time would say that mapping goes on. */
    @Test
    fun theDurationEndsWithAnError() {
        prepare()
        onScreen(size = DpSize(360.dp, 640.dp)) {
            awaitNamed("Van, ready")
            press("Start")
            awaitNamed("Van, connected")
            network.links
                .single()
                .state.value = LinkState.Failed(LinkError.NotAuthorised)
            await("Mapping stopped")
            waitForIdle()

            fun duration() =
                onNodeWithText(" · 0 m", substring = true)
                    .fetchSemanticsNode()
                    .config[Text]
                    .first()
                    .text
            val atTheEnd = duration()
            Thread.sleep(2500)
            waitForIdle()
            assertEquals(atTheEnd, duration())
        }
    }

    @Test
    fun theReceiverWorksForTheMapAndNotForNodesWithGps() {
        prepare()
        onScreen {
            awaitReceiver(SourceStatus.Running)
            awaitNamed("Position, searching")
            val own = profile.withMode("node-1", NodeMode(PositionMode.NODE, setByUser = true))
            runBlocking { stores.profiles.save(own) }
            awaitNamed("Position, node")
            awaitReceiver(SourceStatus.Stopped)
        }
    }

    @Test
    fun tellsWhatTheShellFound() {
        prepare()
        val report =
            StartReport(nothing, listOf(StartNotice.PlainSecrets, StartNotice.FileProblems(listOf("line 3: host"))))
        onScreen(report) {
            await("line 3: host")
            onNodeWithText("1 of 2").assertExists()
            press("Close")
            await("Keys are stored in a file")
            press("Close")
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
        onScreen(StartReport(interrupted)) {
            await("Mapping was interrupted at")
            await("Points that are still being sent: 42")
        }
        onScreen(StartReport(interrupted), isKiosk = true) {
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
        onScreen {
            await("Add a profile")
            val picture = onRoot().captureToImage().toPixelMap()
            // In the bar with the indicators, above its first letter
            assertEquals(Colours.DARK.card, picture[picture.width / 2, 3])
        }
    }
}
