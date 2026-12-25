// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.BindingId
import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.SessionError
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.SessionSummary
import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.exampleReception
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** SCR-03 as in the pictures of `src/jvmTest/resources/golden`. */
class DrivePictureTest : ScreenPicture() {
    private fun words(text: String) = Phrase.Verbatim(text)

    private val upload = Indicator(IndicatorKind.UPLOAD, words("queue 0"), Tone.OK)
    private val indicators =
        listOf(
            Indicator(IndicatorKind.LINK, words("connected"), Tone.OK, "my-app"),
            Indicator(IndicatorKind.POSITION, words("4 m · 11 sat"), Tone.OK),
            Indicator(IndicatorKind.PACKET, words("12 s · −97 dBm · 3 GW"), Tone.NEUTRAL),
            upload,
        )

    private fun heard(
        rssi: Double,
        snr: Double,
    ) = exampleMeasurement(
        receptions = (1..3).map { exampleReception("gw-$it").copy(rssi = Dbm(rssi - it + 1), snr = Db(snr - it + 1)) },
    ).copy(bestLevel = Dbm(rssi))

    private fun live(packets: Long) = SessionSummary(exampleSession(), packets, packets, 300, uploads)

    private val uploads = mapOf(TargetId.TTNMAPPER to mapOf(OutboxState.DONE to 121L))
    private val running =
        HomeState(
            indicators,
            Control.STOP,
            SessionLine(words("Mapping · 42 min"), Tone.OK),
            live = LiveView(heard(-97.0, 7.5), 12.seconds, running = 42.minutes, summary = live(128)),
        )

    /** The longest texts there are. */
    private val crowded =
        running.copy(
            indicators =
                listOf(
                    Indicator(IndicatorKind.LINK, words("reconnecting 14"), Tone.WARN, "Application of the university"),
                    Indicator(IndicatorKind.POSITION, words("last fix 12 min ago"), Tone.WARN),
                    upload.copy(state = words("waiting for Wi-Fi 1280"), tone = Tone.WARN),
                ),
            live = LiveView(heard(-138.0, -12.5), 59.minutes, running = 600.minutes, summary = live(12_800)),
        )

    private fun draw(
        name: String,
        state: HomeState,
        size: Pair<Int, Int>,
        fontScale: Float = 1f,
        insets: WindowInsets = WindowInsets(),
    ) = compare(name, size, fontScale) {
        CompositionLocalProvider(LocalIsPhone provides true) {
            AppFrame(FrameState(AppLayout.PHONE, Screen.DRIVE), {}, insets) { room ->
                DriveScreen(state, {}, room, figures = SessionFigures(12_300.0, 14))
            }
        }
    }

    @Test
    fun whileMapping() = draw("drive", running, 360 to 640, insets = WindowInsets(top = 24.dp, bottom = 32.dp))

    @Test
    fun beforeTheStart() =
        draw("drive-start", HomeState(indicators.map { it.copy(tone = Tone.NEUTRAL) }, missing = missing), 360 to 640)

    private val missing = StartProblem.NO_PROFILE

    @Test
    fun withABanner() {
        val ended = SessionState.Error(exampleSession(), SessionError.Link(BindingId("b"), LinkError.NotAuthorised))
        val banners = BannerQueue().with(listOfNotNull(endedBanner(ended, Remedies(van, isPhone = true))))
        draw("drive-banner", running.copy(control = Control.START, banners = banners), 360 to 640)
    }

    @Test
    fun afterTheStop() {
        val summary = live(128).run { copy(session = session.copy(endedAt = session.startedAt + 42.minutes)) }
        val state = running.copy(control = Control.START, ended = EndedSession(summary, again = 7))
        for ((name, size) in mapOf("drive-summary" to (360 to 640), "drive-summary-sideways" to (740 to 360))) {
            draw(name, state, size)
        }
    }

    @Test
    fun sideways() = draw("drive-sideways", running, 740 to 360, insets = WindowInsets(left = 32.dp, top = 24.dp))

    @Test
    fun withTheLongestTexts() = draw("drive-crowded", crowded, 360 to 640)

    @Test
    fun withTheLongestTextsSideways() = draw("drive-crowded-sideways", crowded, 640 to 360)

    @Test
    fun withLargeLetters() = draw("drive-large-font", running, 360 to 640, fontScale = 2f)
}
