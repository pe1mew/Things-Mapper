// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import nl.pe1mew.thingsmapper.map.Camera
import nl.pe1mew.thingsmapper.map.MapScene
import nl.pe1mew.thingsmapper.map.MapState
import nl.pe1mew.thingsmapper.map.MapStyle
import nl.pe1mew.thingsmapper.map.TileId
import nl.pe1mew.thingsmapper.map.TileImages
import nl.pe1mew.thingsmapper.map.TileSource
import nl.pe1mew.thingsmapper.map.Viewport
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** TC-MA-20, with the bars, the buttons and the camera of the phone itself. */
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
                    AppNavigation(false, SessionLine(Phrase.Verbatim("Mapping · 42 min"), Tone.OK)) { _, place ->
                        IndicatorBar(indicators, { opened++ }, room = place.room, isOpenAtFirst = true)
                    }
                }
            }
            onEachSide("frame") { name ->
                opened = 0
                // The bar, its four rows and the four screens
                controlsAreFree(name, 9)
                for (index in 1..4) onAllNodes(hasClickAction())[index].performClick()
                assertEquals(4, opened, name)
            }
        }

    @Test
    fun nothingOnTheMapLiesUnderTheSystemOrOverlaps() =
        runAndroidComposeUiTest<ComponentActivity> {
            runOnUiThread { checkNotNull(activity).enableEdgeToEdge() }
            val camera = Camera.at(52.0, 5.0, 14.0, Viewport(1, 1))
            val map = MapState(MapScene(), camera)
            val home = HomeState(indicators, Control.START, profile = null)
            setContent {
                ThingsTheme(isDark = false) {
                    AppNavigation(false, null) { _, place ->
                        MapScreen(MapParts(home, MapScreenState(map, noTiles), {}, {}, place))
                    }
                }
            }
            // A map that was moved has the way back
            onRoot().performTouchInput { swipe(center, center + Offset(0f, -100f)) }
            onEachSide("map") { name ->
                // The bar and the four screens; the legend, Start, the layers, the way back and the credit of the map
                val places = controlsAreFree(name, 10)
                for ((i, one) in places.withIndex()) {
                    // The name of the source can be tapped a little above its strip, where the controls go first
                    val others = places.drop(i + 1).filter { "©" !in one.first && "©" !in it.first }
                    others.forEach {
                        assertFalse(
                            one.second.overlaps(it.second),
                            "$name: ${one.first} and ${it.first}",
                        )
                    }
                }
            }
        }

    @Test
    fun nothingInTheDriveViewLiesUnderTheSystem() =
        runAndroidComposeUiTest<ComponentActivity> {
            runOnUiThread { checkNotNull(activity).enableEdgeToEdge() }
            val session = SessionLine(Phrase.Verbatim("Mapping · 42 min"), Tone.OK)
            val live = LiveView(running = 42.minutes)
            val home = HomeState(indicators, Control.STOP, session, live = live)
            setContent {
                ThingsTheme(isDark = true) {
                    AppNavigation(false, null) { _, place -> DriveScreen(home, {}, place.room) }
                }
            }
            onEachSide("drive") { name ->
                // Stop and the four screens
                val controls = controlsAreFree(name, 5).filter { "Stop" in it.first || "upload" in it.first }
                assertEquals(1, controls.size, name)
                val seen =
                    listOf("dBm", "GATEWAYS").map(::hasText) +
                        listOf("connected", "11 sat", "Mapping", "queue 0")
                            .map { hasContentDescription(it, substring = true) }
                for (each in seen) {
                    val place = onNode(each).fetchSemanticsNode().boundsInWindow
                    assertTrue(place in free(), "$name: ${each.description} at $place, free is ${free()}")
                    assertFalse(place.overlaps(controls.single().second), "$name: ${each.description} at $place")
                }
            }
        }

    private val noTiles =
        object : TileImages {
            override val style = MapStyle.STANDARD
            override val attribution = TileSource.OPEN_STREET_MAP.attribution

            override fun image(id: TileId) = null
        }

    private fun AndroidComposeUiTest<ComponentActivity>.onEachSide(
        screen: String,
        test: (String) -> Unit,
    ) {
        for ((name, orientation) in orientations) {
            runOnUiThread { checkNotNull(activity).requestedOrientation = orientation }
            val isUpright = orientation == ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            waitUntil(timeoutMillis = 20_000) { free().let { (it.height > it.width) == isUpright } }
            waitForIdle()
            test(name)
            keepPicture("$screen-$name")
        }
    }

    /** What each control is, and where. */
    private fun AndroidComposeUiTest<ComponentActivity>.controlsAreFree(
        name: String,
        atLeast: Int,
    ): List<Pair<String, Rect>> {
        val free = free()
        val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.size >= atLeast, "$name: ${nodes.size} controls")
        return nodes.map { node ->
            val words = listOf(SemanticsProperties.Text, SemanticsProperties.ContentDescription)
            val what = "${words.map { node.config.getOrNull(it) }}"
            assertTrue(node.boundsInWindow in free, "$name: $what at ${node.boundsInWindow}, free is $free")
            what to node.boundsInWindow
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
