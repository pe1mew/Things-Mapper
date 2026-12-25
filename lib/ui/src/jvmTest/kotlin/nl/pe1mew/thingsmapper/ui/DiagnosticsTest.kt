// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.EventType
import nl.pe1mew.thingsmapper.core.LogLevel
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.ParseError
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.Recovery
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.core.WithheldReason
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** SCR-10 on the whole application: TC-DS-01, 02 and 06. */
@OptIn(ExperimentalTestApi::class)
class DiagnosticsTest : MapperOnScreen() {
    private val tall = DpSize(1000.dp, 1500.dp)
    private val logs = StartReport(Recovery(emptyList(), 0), logs = "/home/me/logs")

    private fun event(
        type: EventType,
        detail: String? = null,
    ) = runBlocking { app.diagnostics.record(type, detail) }

    private fun onDiagnostics(
        report: StartReport = logs,
        isKiosk: Boolean = false,
        test: ComposeUiTest.() -> Unit,
    ) = onScreen(report, isKiosk, tall) {
        if (isKiosk) press("Settings")
        click("Diagnostics")
        await("Events")
        test()
    }

    @Test
    fun countsWhatCameInAndWhatWasSent() {
        prepare()
        runBlocking { settings.set(UploadSettings.consent, true) }
        onScreen(logs, size = tall) {
            awaitNamed("Van, ready")
            click("Start mapping")
            drive()
            receive()
            network.links.last().deliver(
                network.adapter.message("node-1", ParseResult.Error(ParseError.NOT_JSON, "?"), clock.now()),
            )
            click("Diagnostics")
            await("This session")
            awaitNode(hasText("2") and hasText("received"))
            awaitNode(hasText("1") and hasText("not readable"))
            awaitNode(hasText("0") and hasText("reconnected"))
            await("ttnmapper.org")
            await("median")
            awaitRow("Message cannot be read")
            awaitRow("11 sat")
            click("Map")
            click("Stop mapping")
            click("Diagnostics")
            awaitRow("Last session")
            awaitNode(hasText("2") and hasText("received"))
        }
    }

    @Test
    fun saysThatThereWasNoSession() =
        onDiagnostics {
            await("No session since the app was started")
            assertFalse(has("received"))
        }

    @Test
    fun theFilterKeepsWhatItIsAbout() {
        event(EventType.CONNECTED)
        event(EventType.LINK_RETRY, "TIMEOUT, no answer")
        event(EventType.UPLOAD_PAUSED, "CUSTOM, HTTP 404")
        event(EventType.DROPPED, "3")
        event(EventType.LEFT_OUT, "rx_metadata")
        event(EventType.SETTINGS_FILE, "none")
        onDiagnostics {
            awaitRow("Settings file")
            awaitRow("Too many messages")
            awaitRow("TIMEOUT, no answer")
            val shown =
                mapOf(
                    "Connection" to listOf("No connection, tries again"),
                    "Upload" to listOf("Uploads paused"),
                    "Messages" to listOf("Too many messages, some dropped", "Values left out"),
                )
            for ((filter, titles) in shown) {
                awaitRow("Messages")
                awaitNode(isSelectable() and hasText(filter)).performClick()
                awaitGone("Settings file")
                for (title in shown.values.flatten()) {
                    if (title in titles) await(title) else awaitGone(title)
                }
            }
            awaitNode(isSelectable() and hasText("Position")).performClick()
            await("No events yet")
        }
    }

    /** TC-DS-02: what the sheet promises is what the file has. */
    @Test
    fun theReportIsSavedWithoutSecrets() {
        prepare()
        runBlocking {
            settings.set(MappingSettings.experimentName, "at home")
            settings.set(ReceiverSettings.latitude, 51.987)
            settings.set(MappingSettings.freshnessWindow, 7)
        }
        onDiagnostics {
            click("Export bug report")
            await("nobody")
            result = SaveResult.CANCELLED
            click("Save as a file")
            runOnIdle { assertEquals(0, packed.size) }
            result = SaveResult.FAILED
            click("Save as a file")
            await("could not be written")
            result = SaveResult.SAVED
            awaitNode(isToggleable() and hasText("Include the last raw messages", substring = true)).performClick()
            click("Save as a file")
            awaitGone("nobody")
            val (name, files) = packed.single()
            assertTrue(Regex("""thingsmapper-report-\d{8}T\d{6}Z\.zip""").matches(name), name)
            assertEquals(listOf("report.txt", "events.log", "messages.json"), files.map { it.name })
            val report = files.first().text
            for (part in listOf(
                "position.freshnessWindow = 7",
                "mapping.experimentName is set",
                "position.latitude is set",
            )) {
                assertContains(report, part)
            }
            for (part in listOf("at home", "51.987", "a-long-key")) assertFalse(part in report, report)
        }
    }

    /** Off until the user ticks it, every time. */
    @Test
    fun theMessagesAreInItOnlyWhenAsked() =
        onDiagnostics {
            click("Export bug report")
            awaitNode(isToggleable() and hasText("Include the last raw messages", substring = true)).assertIsOff()
            click("Save as a file")
            awaitGone("nobody")
            assertEquals(listOf("report.txt", "events.log"), packed.single().second.map { it.name })
        }

    /** TC-SO-12. */
    @Test
    fun theLogLevelIsOneOfAllSettings() =
        onDiagnostics {
            await("1 more setting")
            assertFalse(has("Log level"))
            click("Show all")
            await("The log is in /home/me/logs")
            click("Log level")
            onAllNodesWithText("Debug").onLast().performClick()
            waitUntil(timeoutMillis = LONG) { settings.observe(AppSettings.logLevel).value == LogLevel.DEBUG }
        }

    @Test
    fun withoutALogThereIsNoLevel() {
        runBlocking { settings.set(AppSettings.showAll, true) }
        onDiagnostics(StartReport(Recovery(emptyList(), 0))) { assertFalse(has("Log level")) }
    }

    /** It has no place for a file yet (WP-3.1). */
    @Test
    fun theKioskSavesNothing() = onDiagnostics(isKiosk = true) { assertFalse(has("Export bug report")) }

    @Test
    fun theIndicatorsLeadToWhatHappened() {
        fun HomeState.of(
            kind: IndicatorKind,
            isPhone: Boolean = false,
        ) = detailsOf(kind, isPhone)
        val with = HomeState(profile = van)
        assertEquals(HomeEvent.EditProfile, HomeState().of(IndicatorKind.LINK))
        assertEquals(HomeEvent.ShowDetails(EventFilter.LINK), with.of(IndicatorKind.LINK))
        assertEquals(HomeEvent.OpenSettings(SettingsPage.MAPPING), with.of(IndicatorKind.POSITION))
        assertEquals(HomeEvent.ShowDetails(EventFilter.POSITION), with.of(IndicatorKind.POSITION, isPhone = true))
        assertEquals(HomeEvent.ShowDetails(EventFilter.ALL), with.of(IndicatorKind.PACKET))
        assertEquals(HomeEvent.ShowDetails(EventFilter.UPLOAD), with.of(IndicatorKind.UPLOAD))
    }

    @Test
    fun everyEventHasWordsOfItsOwn() {
        assertEquals(
            EventType.entries.size,
            EventType.entries
                .map { it.title }
                .toSet()
                .size,
        )
        assertEquals(
            WithheldReason.entries.size,
            WithheldReason.entries
                .map { it.title }
                .toSet()
                .size,
        )
    }

    /** A day of its own above the events of that day. */
    @Test
    fun theDayIsThatOfTheUser() {
        val late = EpochNanos(1_700_000_000_000_000_000)
        assertEquals("2023-11-14", localDay(late, TimeZone.UTC))
        assertEquals("2023-11-15", localDay(late, TimeZone.of("Europe/Helsinki")))
        assertEquals("thingsmapper-report-20231114T221320Z.zip", reportName(late))
    }

    @Test
    fun theReportHasOnlyWhatDiffersFromTheDefault() {
        fixed[MappingSettings.accuracyWarning] = 20
        runBlocking { settings.set(MappingSettings.freshnessWindow, 7) }
        val expected = listOf("position.freshnessWindow = 7", "position.accuracyWarning = 20 (by the settings file)")
        assertEquals(expected, app.settings.reportLines())
    }

    @Test
    fun theNewestStandsAbove() {
        event(EventType.CONNECTING)
        event(EventType.CONNECTED)
        onDiagnostics {
            awaitRow("Connecting")

            fun top(text: String) = onNode(hasText(text)).fetchSemanticsNode().positionInRoot.y
            assertTrue(top("Connected") < top("Connecting"))
        }
    }
}
