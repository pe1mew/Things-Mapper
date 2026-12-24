// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** TC-MA-20 for the frame and the indicators, with the bars, the buttons and the camera of the phone itself. */
@OptIn(ExperimentalTestApi::class)
class PhoneFrameTest {
    private val indicators =
        listOf(
            Indicator(IndicatorKind.LINK, Phrase.Verbatim("connected"), Tone.OK, "my-app"),
            Indicator(IndicatorKind.POSITION, Phrase.Verbatim("4 m · 11 sat"), Tone.OK),
            Indicator(IndicatorKind.PACKET, Phrase.Verbatim("3 s · −97 dBm · 3 GW"), Tone.NEUTRAL),
            Indicator(IndicatorKind.UPLOAD, Phrase.Verbatim("queue 0"), Tone.OK),
        )

    @Test
    fun nothingLiesUnderTheSystem() =
        runAndroidComposeUiTest<ComponentActivity> {
            runOnUiThread { checkNotNull(activity).enableEdgeToEdge() }
            var opened = 0
            setContent {
                ThingsTheme(isDark = false) {
                    AppNavigation(false, SessionLine(Phrase.Verbatim("Mapping · 42 min"), Tone.OK)) { _, room ->
                        IndicatorBar(indicators, { opened++ }, room = room, isOpenAtFirst = true)
                    }
                }
            }
            for ((name, orientation) in orientations) {
                runOnUiThread { checkNotNull(activity).requestedOrientation = orientation }
                val isUpright = orientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                waitUntil(timeoutMillis = 20_000) { free().let { (it.height > it.width) == isUpright } }
                waitForIdle()
                opened = 0
                val free = free()
                // The bar, its four rows and the four screens
                for (index in 0..8) {
                    val control = onAllNodes(hasClickAction())[index]
                    val node = control.fetchSemanticsNode()
                    val what = "$name: ${node.config.getOrNull(SemanticsProperties.Text)} at ${node.boundsInWindow}"
                    assertTrue(node.boundsInWindow in free, "$what, free is $free")
                }
                for (index in 1..4) onAllNodes(hasClickAction())[index].performClick()
                assertEquals(4, opened, name)
                keepPicture(name)
            }
        }

    private val orientations =
        mapOf(
            "upright" to ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
            "left" to ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
            "right" to ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE,
        )

    /** The part of the window that the system leaves free, as the system itself says. */
    private fun AndroidComposeUiTest<ComponentActivity>.free(): Rect {
        val view = checkNotNull(activity).window.decorView
        val types = WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        val insets = checkNotNull(ViewCompat.getRootWindowInsets(view)).getInsets(types)
        return Rect(
            insets.left.toFloat(),
            insets.top.toFloat(),
            (view.width - insets.right).toFloat(),
            (view.height - insets.bottom).toFloat(),
        )
    }

    private operator fun Rect.contains(other: Rect) =
        other.left >= left - 1 && other.top >= top - 1 && other.right <= right + 1 && other.bottom <= bottom + 1

    /** In `build/outputs/connected_android_test_additional_output`, to look at. */
    private fun keepPicture(name: String) {
        val folder = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: return
        val picture = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(folder, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
