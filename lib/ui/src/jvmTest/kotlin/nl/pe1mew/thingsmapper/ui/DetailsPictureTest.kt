// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.AppInfo
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.Counters
import nl.pe1mew.thingsmapper.core.DeliveryDelays
import nl.pe1mew.thingsmapper.core.DiagnosticsEvent
import nl.pe1mew.thingsmapper.core.EventType
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.PauseReason
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.TargetState
import nl.pe1mew.thingsmapper.core.UploadActivity
import nl.pe1mew.thingsmapper.core.UploadStatus
import nl.pe1mew.thingsmapper.core.WithheldReason
import nl.pe1mew.thingsmapper.testing.EXAMPLE_START
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/** SCR-10 and SCR-11 as the maintainer approved them. */
class DetailsPictureTest : ScreenPicture() {
    private val fix =
        Fix(EXAMPLE_START, 51.98512, 5.89873, PositionLabel.NMEA, accuracyM = 4.0, satellites = 11, hdop = 0.9)
    private val delays = (List(60) { 800L } + List(30) { 1200L } + List(4) { 2100L } + List(6) { 14_000L })
    private val counters =
        Counters(
            messages = 128,
            notMapped = 3,
            parseErrors = 1,
            dropped = 0,
            queueDepth = 2,
            reconnects = 1,
            delays = delays.fold(DeliveryDelays()) { all, delay -> all.with(delay) },
            late = 6,
        )

    private fun at(seconds: Int) = EXAMPLE_START + (-seconds).seconds

    private fun event(
        seconds: Int,
        type: EventType,
        detail: String? = null,
    ) = DiagnosticsEvent(at(seconds), type.kind, DiagnosticsEvent.message(type, detail))

    private val events =
        listOf(
            event(20, EventType.UPLOAD_PAUSED, "CUSTOM, ENDPOINT_NOT_FOUND, HTTP 404"),
            event(48, EventType.CONNECTED),
            event(60, EventType.LINK_RETRY, "TIMEOUT, no answer within 10 s"),
            event(95, EventType.UNREADABLE, "NOT_JSON"),
            event(130, EventType.FIX, "nmea"),
            event(140, EventType.SEARCHING),
            event(100_000, EventType.SETTINGS_FILE, "none, out of /etc/things-mapper"),
        )
    private val public =
        TargetCounts(
            UploadStatus(
                TargetState(TargetId.TTNMAPPER, lastStatus = "HTTP 200", lastAttemptAt = at(8)),
                UploadActivity.IDLE,
                0,
            ),
            mapOf(OutboxState.DONE to 119L, OutboxState.WITHHELD to 3L),
            mapOf(WithheldReason.SATELLITES to 2L, WithheldReason.ACCURACY to 1L),
        )
    private val own =
        TargetCounts(
            UploadStatus(
                TargetState(
                    TargetId.CUSTOM,
                    pausedSince = at(20),
                    pauseReason = PauseReason.ENDPOINT_NOT_FOUND,
                    lastStatus = "HTTP 404",
                    lastAttemptAt = at(20),
                ),
                UploadActivity.PAUSED,
                14,
            ),
            mapOf(OutboxState.DONE to 105L, OutboxState.PENDING to 14L, OutboxState.REJECTED to 1L),
        )
    private val state =
        DiagnosticsState(
            counters,
            isMapping = true,
            targets = listOf(public, own),
            position = PositionStatus(PositionState.Current(fix), EXAMPLE_START + 1.seconds),
            events = events,
            hasFiles = true,
            logs = "/home/me/.local/state/things-mapper",
        )
    private val facts =
        SettingsFacts(
            installation = "3f2b8c1e-5a7d-4e90-b6c4-0d9e7a51f8b2",
            version = "1.0.0",
            targets = setOf(TargetId.TTNMAPPER, TargetId.CUSTOM),
        )

    private class Look(
        val size: Pair<Int, Int>,
        val layout: AppLayout = AppLayout.PHONE,
        val fontScale: Float = 1f,
    )

    private fun draw(
        name: String,
        screen: Screen,
        look: Look,
        content: @Composable (ScreenPlace) -> Unit,
    ) {
        val measures = if (look.layout == AppLayout.KIOSK) Measures.KIOSK else Measures.USUAL
        compare(name, look.size, look.fontScale, measures) {
            CompositionLocalProvider(LocalIsPhone provides (look.layout == AppLayout.PHONE)) {
                val isPhone = look.layout == AppLayout.PHONE
                val bars = if (isPhone) WindowInsets(top = 24.dp, bottom = 32.dp) else WindowInsets()
                AppFrame(FrameState(look.layout, screen), {}, bars) { content(ScreenPlace(look.layout, it) {}) }
            }
        }
    }

    private fun diagnostics(
        name: String,
        state: DiagnosticsState,
        look: Look,
        showsAll: Boolean = false,
    ) = draw(name, Screen.DIAGNOSTICS, look) { place ->
        val values = SettingValues(mapOf(AppSettings.showAll to showsAll))
        DiagnosticsScreen(state, {}, SettingsParts(SettingsState(values = values), {}, place))
    }

    private fun about(
        name: String,
        look: Look,
        page: AboutPage = AboutPage.MAIN,
    ) = draw(name, Screen.ABOUT, look) { place ->
        val app = AppInfo("1.0.0", "linux", "Debian 12", EXAMPLE_START)
        AboutScreen(AboutParts(app, facts, place, {}.takeIf { look.layout != AppLayout.KIOSK }), page)
    }

    @Test
    fun theDiagnostics() = diagnostics("diagnostics", state, Look(360 to 1500))

    @Test
    fun theDiagnosticsWithLargeLetters() =
        diagnostics("diagnostics-large-font", state, Look(360 to 1500, fontScale = 2f))

    @Test
    fun theDiagnosticsOnTheDesktop() =
        diagnostics("diagnostics-desktop", state, Look(1024 to 900, AppLayout.DESKTOP), showsAll = true)

    @Test
    fun theDiagnosticsOnTheKiosk() =
        diagnostics("diagnostics-kiosk", state.copy(hasFiles = false), Look(800 to 480, AppLayout.KIOSK))

    @Test
    fun beforeTheFirstSession() {
        val nothing = PositionStatus(PositionState.NoSource(SourceProblem.NOT_CHOSEN), EXAMPLE_START)
        val first = DiagnosticsState(position = nothing, events = emptyList(), hasFiles = true)
        diagnostics("diagnostics-empty", first, Look(360 to 640))
    }

    @Test
    fun theReport() =
        diagnostics(
            "diagnostics-report",
            state.copy(report = ReportStep(ways = FileWays(canShare = true))),
            Look(360 to 640),
        )

    @Test
    fun about() = about("about", Look(360 to 860))

    @Test
    fun aboutWithLargeLetters() = about("about-large-font", Look(360 to 1400, fontScale = 2f))

    @Test
    fun aboutOnTheDesktop() = about("about-desktop", Look(1024 to 720, AppLayout.DESKTOP))

    @Test
    fun aboutOnTheKiosk() = about("about-kiosk", Look(800 to 480, AppLayout.KIOSK))

    @Test
    fun privacy() = about("about-privacy", Look(360 to 1100), AboutPage.PRIVACY)

    @Test
    fun theLibraries() = about("about-libraries", Look(360 to 860), AboutPage.LIBRARIES)

    @Test
    fun theLicence() = about("about-licence", Look(360 to 860), AboutPage.GPL_3)
}
