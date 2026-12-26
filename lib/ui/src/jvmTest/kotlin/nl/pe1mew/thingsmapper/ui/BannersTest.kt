// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.EventType
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.NodeHint
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.ParseError
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.PauseReason
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.SessionAlerts
import nl.pe1mew.thingsmapper.core.SessionError
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.Since
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.TargetState
import nl.pe1mew.thingsmapper.core.UploadActivity
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.core.UploadStatus
import nl.pe1mew.thingsmapper.testing.exampleSession
import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** SCR-13: the banners, and what their buttons do. */
@OptIn(ExperimentalTestApi::class)
class BannersTest : MapperOnScreen() {
    private val refused = LinkState.Backoff(LinkError.Certificate("lab.example", "Home CA"))
    private val desktop = Remedies(van, isPhone = false)
    private val everything = SessionAlerts(Since(0), null, Since(0), Since(0), isUnreadable = true)

    private fun ComposeUiTest.start() {
        awaitNamed("Van, ready")
        press("Start")
        awaitNamed("Van, connected")
    }

    private fun ComposeUiTest.gone(text: String) = waitUntil(timeoutMillis = LONG) { !has(text) }

    private fun kinds(
        alerts: SessionAlerts,
        remedies: Remedies = desktop,
    ) = alerts.banners(remedies, isLocationOff = false) { 45.seconds }.map { it.key.kind }

    private fun words(banner: Banner) = (banner.title as Phrase.Known).args.last()

    @Test
    fun everyAlertHasItsBanner() {
        assertEquals(emptyList<BannerKind>(), kinds(SessionAlerts()))
        val all = listOf(BannerKind.LINK_DOWN, BannerKind.UNREADABLE, BannerKind.NO_PACKET, BannerKind.NO_POSITION)
        assertEquals(all, kinds(everything))
        // The certificate says why there is no link
        val certificate = everything.copy(certificate = LinkError.Certificate("a", "b"))
        assertEquals(listOf(BannerKind.CERTIFICATE) + all.drop(1), kinds(certificate))
        assertEquals(
            listOf(BannerKind.CERTIFICATE),
            kinds(certificate.copy(linkDown = null, silent = null, noPosition = null, isUnreadable = false)),
        )
    }

    @Test
    fun theTimeGoesInStepsThatCanBeRead() {
        fun title(after: Duration) =
            words(SessionAlerts(silent = Since(0)).banners(desktop, isLocationOff = false) { after }.single())
        assertEquals(time(40.seconds), title(49.seconds))
        assertEquals(time(50.seconds), title(59.seconds))
        assertEquals(time(1.minutes), title(100.seconds))
    }

    @Test
    fun aButtonOnlyWhereItHelps() {
        fun events(remedies: Remedies) =
            everything.banners(remedies, isLocationOff = false) { 45.seconds }.flatMap { it.buttons }.map { it.event }
        val source = HomeEvent.OpenSettings(SettingsPage.MAPPING)
        val link = HomeEvent.ShowDetails(EventFilter.LINK)
        val all = HomeEvent.ShowDetails(EventFilter.ALL)
        assertEquals(listOf(link, HomeEvent.EditProfile, all, source), events(desktop))
        assertEquals(listOf(link, HomeEvent.EditProfile, all), events(Remedies(van, isPhone = true)))
        // The owner of the device has made this one in a file
        val ofTheOwner = Remedies(van.copy(id = ProfileId("file:van")), isPhone = false)
        assertEquals(listOf(link, all, source), events(ofTheOwner))
        val storage = SessionState.Error(exampleSession(), SessionError.Storage("full"))
        assertEquals(0, endedBanner(storage, desktop)?.buttons?.size)
    }

    @Test
    fun aPauseSaysWhyAndWhatHelps() {
        fun banner(
            target: TargetId,
            reason: PauseReason,
            activity: UploadActivity = UploadActivity.PAUSED,
        ) = UploadStatus(TargetState(target, pauseReason = reason), activity).banner()
        assertNull(banner(TargetId.CUSTOM, PauseReason.NO_ANSWER, UploadActivity.RETRYING))
        for (target in TargetId.entries) {
            val texts = PauseReason.entries.map { banner(target, it)?.text }
            assertEquals(PauseReason.entries.size, texts.toSet().size)
        }
        val edit = HomeEvent.OpenSettings(SettingsPage.MY_SERVER)
        val details = HomeEvent.ShowDetails(EventFilter.UPLOAD)
        val public = banner(TargetId.TTNMAPPER, PauseReason.ACCESS_REFUSED)
        val own = banner(TargetId.CUSTOM, PauseReason.ACCESS_REFUSED)
        assertEquals(listOf(HomeEvent.RetryNow(TargetId.TTNMAPPER), details), public?.buttons?.map { it.event })
        assertEquals(listOf(HomeEvent.RetryNow(TargetId.CUSTOM), details, edit), own?.buttons?.map { it.event })
        assertTrue(own?.key != public?.key && own?.text != public?.text)
    }

    @Test
    fun onlyWhatThePositionNeedsHelpWithHasHelp() {
        fun buttons(reason: NoPositionReason) =
            NodeHint
                .NoPosition("a", reason)
                .banner()
                .buttons.size
        assertEquals(listOf(1, 1, 0), NoPositionReason.entries.map { buttons(it) })
        assertTrue(
            NodeHint.NoPosition("a", NoPositionReason.NO_FIX).banner().key !=
                NodeHint.SendsPosition("a", van.id).banner().key,
        )
    }

    @Test
    fun aRefusedKeyLeadsToTheProfile() {
        prepare()
        onScreen {
            start()
            network.links
                .single()
                .state.value = LinkState.Failed(LinkError.NotAuthorised)
            await("the server refused the key")
            onNodeWithText("Edit profile").performClick()
            await("API key")
            onNodeWithText("Save").assertExists()
        }
    }

    @Test
    fun aCertificateIsToldOncePerSession() {
        prepare()
        onScreen {
            start()
            network.links
                .single()
                .state.value = refused
            await("The certificate of host is not accepted")
            await("It is for lab.example, issued by Home CA.")
            press("Close")
            gone("The certificate")
            network.links
                .single()
                .state.value = LinkState.Connected
            awaitNamed("Van, connected")
            network.links
                .single()
                .state.value = refused
            awaitNamed("reconnecting")
            waitForIdle()
            onAllNodesWithText("The certificate", substring = true).assertCountEquals(0)
            press("Stop")
            await("Mapping stopped")
            start()
            network.links
                .last()
                .state.value = refused
            await("The certificate of host is not accepted")
        }
    }

    @Test
    fun messagesOfAnotherServerLeadToTheProfile() {
        prepare()
        onScreen {
            start()
            repeat(10) {
                val message =
                    network.adapter.message(
                        "node-1",
                        ParseResult.Error(ParseError.NOT_JSON, "x"),
                        clock.now(),
                    )
                network.links.last().deliver(message)
            }
            await("Messages arrive that the app cannot read")
            onNodeWithText("Edit profile").performClick()
            await("API key")
        }
    }

    @Test
    fun aNodeThatStartsToSendItsPositionIsToldAndCanBeUndone() {
        prepare(van.withMode("node-1", NodeMode(PositionMode.APP, setByUser = false)))
        onScreen {
            start()
            receive(nodePosition = NodePosition.Found(52.0, 5.0))
            await("node-1 sends its own position")
            awaitNamed("Position, node")
            onNodeWithText("Undo").performClick()
            gone("sends its own position")
            awaitNamed("Position, searching")
            val mode =
                runBlocking {
                    stores.profiles
                        .profiles()
                        .first()
                        .single()
                        .modeOf("node-1")
                }
            assertEquals(NodeMode(PositionMode.APP, setByUser = true), mode)
        }
    }

    @Test
    fun aNodeWithoutAPositionLeadsToTheHelp() {
        prepare(van.withOwnPosition("node-1"))
        onScreen {
            start()
            repeat(3) { receive() }
            await("Your network server does not decode the messages of node-1")
            onNodeWithText("What to do").performClick()
            await("Setting up an application for mapping")
            waitForIdle()
            onNodeWithText("A node with GPS places its own points.", substring = true).assertIsDisplayed()
        }
    }

    /** The fifth of six lies below the edge of a phone that is held sideways. */
    @Test
    fun theHelpOpensAtItsStep() {
        for ((step, isWhole) in listOf(null to false, 5 to true)) {
            runSkikoComposeUiTest(Size(568f, 320f)) {
                setContent { ThingsTheme(isDark = false) { HelpSheet(step) {} } }
                waitForIdle()
                val place = onNodeWithText("A node with GPS places its own points.", substring = true)
                val shown = place.fetchSemanticsNode().run { boundsInRoot.height / size.height }
                assertEquals(isWhole, shown == 1f, "step $step: $shown of it is in sight")
            }
        }
    }

    private fun paused(target: TargetId) =
        runBlocking {
            val state =
                TargetState(
                    target,
                    failuresInARow = 3,
                    pausedSince = clock.now(),
                    pauseReason = PauseReason.ENDPOINT_NOT_FOUND,
                    nextProbeAt = clock.now() + 1.hours,
                )
            stores.targets.save(state)
        }

    @Test
    fun aPausedUploadCanBeTriedAgain() {
        prepare(van.copy(contribute = true))
        runBlocking { settings.set(UploadSettings.consent, true) }
        paused(TargetId.TTNMAPPER)
        http.onRequest = { uploadAnswer(404) }
        onScreen {
            runBlocking { app.open() }
            await("Uploads to ttnmapper.org are paused")
            onAllNodesWithText("Edit endpoint").assertCountEquals(0)
            start()
            drive()
            receive()
            drive(lat = 52.0001)
            // The first of a session tries whether it works again
            waitUntil(timeoutMillis = LONG) { http.requests.size == 1 }
            waitForIdle()
            assertTrue(has("are paused"))
            http.onRequest = { uploadAnswer(200, """{"success":true}""") }
            onNodeWithText("Retry now").performClick()
            gone("are paused")
            waitUntil(timeoutMillis = LONG) { http.requests.size == 2 }
        }
    }

    /** The list shows only what the banner is about, and stays there. */
    @Test
    fun detailsLeadToWhatHappened() {
        prepare()
        runBlocking {
            settings.set(UploadSettings.consent, true)
            app.diagnostics.record(EventType.CONNECTED)
            app.diagnostics.record(EventType.UPLOAD_PAUSED, "TTNMAPPER, HTTP 404")
        }
        paused(TargetId.TTNMAPPER)
        onScreen(size = DpSize(1000.dp, 760.dp)) {
            runBlocking { app.open() }
            await("are paused")
            onNodeWithText("Details").performClick()
            awaitRow("TTNMAPPER, HTTP 404")
            assertFalse(has("Connected"))
        }
    }

    @Test
    fun withoutASessionAPauseCanBeEndedToo() {
        prepare()
        runBlocking { settings.set(UploadSettings.consent, true) }
        paused(TargetId.TTNMAPPER)
        onScreen {
            runBlocking { app.open() }
            await("are paused")
            onNodeWithText("Retry now").performClick()
            gone("are paused")
        }
    }

    @Test
    fun aPausedServerLeadsToItsForm() {
        prepare()
        runBlocking { settings.set(UploadSettings.customEnabled, true) }
        paused(TargetId.CUSTOM)
        onScreen {
            runBlocking { app.open() }
            await("Uploads to your server are paused")
            onNodeWithText("Edit endpoint").performClick()
            await("Address (URL)")
        }
    }
}
