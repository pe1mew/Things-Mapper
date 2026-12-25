// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.test.Test

/**
 * The screenshot tests of WP-2.10: the parts of the screens look as in the pictures of `src/jvmTest/resources/golden`.
 * After a wanted change draw them again with `-Pgolden=update` and look at each of them.
 */
class PictureTest : ScreenPicture() {
    private val link = Indicator(IndicatorKind.LINK, words("connected"), Tone.OK, "my-app", words("my-app"))
    private val upload = Indicator(IndicatorKind.UPLOAD, words("queue 0"), Tone.OK, brief = words("0"))
    private val position = Indicator(IndicatorKind.POSITION, words("4 m · 11 sat"), Tone.OK, brief = words("4 m"))
    private val packet =
        Indicator(IndicatorKind.PACKET, words("3 s · −97 dBm · 3 GW"), Tone.NEUTRAL, brief = words("−97 dBm"))
    private val session = SessionLine(words("Mapping · 42 min"), Tone.OK)

    private fun words(text: String) = Phrase.Verbatim(text)

    private val usual = listOf(link, position, packet, upload)

    /** The strip over a map: usual, with a long name, with one and with three problems, and folded out. */
    @Test
    fun indicators() =
        compare("indicators", 360 to 520) {
            val lost = link.copy(state = words("reconnecting 3"), tone = Tone.WARN, brief = words("reconnecting 3"))
            val long = "a-name-of-forty-characters-for-an-applic"
            val late = packet.copy(state = words("late 45 s · −102 dBm"), tone = Tone.WARN, brief = words("late 45 s"))
            val refused = upload.copy(state = words("rejected 2"), tone = Tone.ERROR, brief = words("rejected 2"))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IndicatorBar(usual, {})
                IndicatorBar(listOf(link.copy(name = long, brief = words(long)), position, packet, upload), {})
                IndicatorBar(listOf(lost, position, packet, upload), {})
                IndicatorBar(listOf(lost, position, late, refused), {})
                IndicatorBar(listOf(lost.copy(name = long), position, late, refused), {}, isOpenAtFirst = true)
            }
        }

    /** At 200 %, with a status bar above the strip. */
    @Test
    fun indicatorsWithALargeFont() =
        compare("indicators-large-font", 360 to 480, fontScale = 2f) {
            IndicatorBar(usual, {}, room = PaddingValues(top = 24.dp), isOpenAtFirst = true)
        }

    @Test
    fun indicatorsOnTheKiosk() =
        compare("indicators-kiosk", 800 to 280, measures = Measures.KIOSK) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IndicatorBar(usual, {})
                IndicatorBar(usual, {}, isOpenAtFirst = true)
            }
        }

    @Composable
    private fun Content(room: PaddingValues) {
        Box(Modifier.fillMaxSize().background(LocalColours.current.outline).padding(room)) {
            Box(Modifier.fillMaxSize().background(LocalColours.current.surface))
        }
    }

    /** With a status bar above and the buttons of the system below; the screen goes on under the first. */
    @Test
    fun phone() =
        compare("phone", 360 to 640) {
            val insets = WindowInsets(top = 24.dp, bottom = 32.dp)
            AppFrame(FrameState(AppLayout.PHONE, Screen.SESSIONS, session), {}, insets) { Content(it) }
        }

    /** The camera at the left, the buttons at the right. */
    @Test
    fun phoneSideways() =
        compare("phone-sideways", 740 to 360) {
            val insets = WindowInsets(left = 32.dp, top = 24.dp, right = 48.dp)
            AppFrame(FrameState(AppLayout.PHONE, Screen.STATISTICS, session), {}, insets) { Content(it) }
        }

    @Test
    fun desktop() =
        compare("desktop", 1024 to 600) {
            AppFrame(FrameState(AppLayout.DESKTOP, Screen.PROFILES, session), {}, WindowInsets()) { Content(it) }
        }

    @Test
    fun kiosk() =
        compare("kiosk", 800 to 480, measures = Measures.KIOSK) {
            AppFrame(FrameState(AppLayout.KIOSK, Screen.SETTINGS, session), {}, WindowInsets()) { Content(it) }
        }

    @Test
    fun banners() =
        compare("banners", 360 to 400) {
            val paused =
                Banner(
                    BannerKey(BannerKind.UPLOAD_PAUSED),
                    words("Uploads to ttnmapper.org are paused"),
                    words("Endpoint not found (404). Your measurements are kept and sent when it works again."),
                    listOf(
                        BannerButton(words("Retry now"), HomeEvent.ShowPoints),
                        BannerButton(words("Edit endpoint"), HomeEvent.ShowPoints),
                    ),
                )
            val ended =
                Banner(
                    BannerKey(BannerKind.SESSION_ENDED),
                    words("Mapping stopped: the server refused the key."),
                    buttons = listOf(BannerButton(words("Edit profile"), HomeEvent.ShowPoints)),
                )
            val hidden =
                Banner(
                    BannerKey(BannerKind.POINTS_HIDDEN),
                    words("Your points are hidden"),
                    buttons = listOf(BannerButton(words("Show"), HomeEvent.ShowPoints)),
                )
            Column(Modifier.padding(8.dp), Arrangement.spacedBy(8.dp)) {
                BannerHost(BannerQueue().with(listOf(paused, hidden)), {})
                BannerHost(BannerQueue().with(listOf(ended)), {})
                BannerHost(BannerQueue().with(listOf(hidden)), {})
            }
        }

    @Test
    fun secretField() =
        compare("secret-field", 360 to 200) {
            Column(Modifier.padding(8.dp), Arrangement.spacedBy(8.dp)) {
                val key = TextFieldState("not-a-real-key")
                SecretField(key, "API key", Modifier.width(344.dp), "Paste an API key from the console")
                SecretField(key, "Password", Modifier.width(344.dp), "Has a space", isWrong = true)
            }
        }

    /** Every icon, every tone and every size of text. */
    @Test
    fun symbolsAndLetters() =
        compare("symbols", 360 to 336) {
            Column(Modifier.padding(8.dp), Arrangement.spacedBy(8.dp)) {
                FlowRow(Modifier, Arrangement.spacedBy(12.dp), Arrangement.spacedBy(8.dp)) {
                    Symbol.entries.forEach { Icon(it.vector, null) }
                }
                Row(Modifier, Arrangement.spacedBy(12.dp)) { Tone.entries.forEach { ToneDot(it) } }
                with(MaterialTheme.typography) {
                    for (style in listOf(headlineSmall, titleMedium, bodyLarge, bodyMedium, labelLarge, labelMedium)) {
                        Text("Things Mapper 0123 −97", style = style)
                    }
                }
            }
        }
}
