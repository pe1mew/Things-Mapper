// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** REQ-F-060, TC-KI-14: on a Raspberry Pi the window gets the first finger as a mouse, and no other. */
class ZoomTest : MapImageTest() {
    private val state = MapState(scene, camera)
    private val opened = mutableListOf<Int>()
    private var time = 0L

    private val window by lazy {
        ImageComposeScene(view.width, view.height, Density(1f)) {
            Box(Modifier.fillMaxSize()) {
                MapView(state, NoTiles(MapStyle.STANDARD), Modifier.fillMaxSize(), onGateway = opened::add)
                ZoomButtons(state, "in", "out", Modifier.align(Alignment.BottomEnd), size = 64.dp)
            }
        }
    }

    @AfterTest
    fun close() = window.close()

    private fun frame() = window.render(time).also { time += 16_000_000L }

    private fun mouse(
        type: PointerEventType,
        x: Float,
        y: Float,
    ) = window.sendPointerEvent(type, Offset(x, y), button = PointerButton.Primary)

    private fun fingers(vararg places: Pair<Float, Float>) =
        state.touched(places.mapIndexed { i, (x, y) -> Finger(i, x, y) })

    /** Where on the screen this place of the world is now. */
    private fun Pair<Double, Double>.now() =
        state.camera.run {
            Offset(screenX(first, second).toFloat(), screenY(first, second).toFloat())
        }

    @Test
    fun whatLiesUnderTwoFingersStaysUnderThem() {
        frame()
        val under = camera.worldX(100.0, 150.0) to camera.worldY(100.0, 150.0)
        val other = camera.worldX(200.0, 150.0) to camera.worldY(200.0, 150.0)
        fingers(100f to 150f)
        mouse(PointerEventType.Press, 100f, 150f)
        fingers(100f to 150f, 200f to 150f)
        for (i in 1..10) {
            fingers(100f - 5 * i to 150f + 2 * i, 200f + 5 * i to 150f + 2 * i)
            mouse(PointerEventType.Move, 100f - 5 * i, 150f + 2 * i)
        }
        assertEquals(14.0, state.camera.zoom, 1e-6)
        assertTrue((under.now() - Offset(50f, 170f)).getDistance() < 0.1f, "${under.now()}")
        assertTrue((other.now() - Offset(250f, 170f)).getDistance() < 0.1f, "${other.now()}")
        // The finger that stays does not move the map: its mouse would make it jump
        val after = state.camera
        fingers(50f to 170f)
        mouse(PointerEventType.Move, 90f, 200f)
        assertEquals(after, state.camera)
        fingers()
        mouse(PointerEventType.Release, 90f, 200f)
        // The next touch does
        fingers(100f to 150f)
        mouse(PointerEventType.Press, 100f, 150f)
        for (i in 1..5) mouse(PointerEventType.Move, 100f + 10 * i, 150f)
        assertTrue(state.camera.x < after.x)
        mouse(PointerEventType.Release, 150f, 150f)
    }

    @Test
    fun aMouseStillWorksAfterTwoFingers() {
        frame()
        fingers(100f to 150f)
        mouse(PointerEventType.Press, 100f, 150f)
        fingers(100f to 150f, 200f to 150f)
        fingers(90f to 150f, 200f to 150f)
        fingers()
        mouse(PointerEventType.Release, 90f, 150f)
        val after = state.camera
        window.touch(Offset(100f, 150f), Offset(200f, 150f))
        assertTrue(state.camera.x < after.x)
    }

    @Test
    fun twoFingersAreNoTapOnAGateway() {
        scene.addGateway(lat(150), lon(100))
        state.changed()
        frame()
        fingers(100f to 150f)
        mouse(PointerEventType.Press, 100f, 150f)
        fingers(100f to 150f, 200f to 150f)
        fingers(100f to 150f, 201f to 150f)
        fingers()
        mouse(PointerEventType.Release, 100f, 150f)
        frame()
        assertEquals(emptyList(), opened)
        window.touch(Offset(100f, 150f))
        frame()
        assertEquals(listOf(0), opened)
    }

    /** What lies over the map, or beside it, keeps its touches. */
    @Test
    fun fingersThatTheMapDoesNotGetDoNothing() {
        frame()
        fingers(100f to 150f, 200f to 150f)
        fingers(50f to 150f, 250f to 150f)
        assertEquals(camera, state.camera, "without a press")
        mouse(PointerEventType.Press, 100f, 150f)
        fingers(100f to 150f, 500f to 150f)
        fingers(100f to 150f, 600f to 150f)
        assertEquals(camera, state.camera, "beside the map")
    }

    @Test
    fun theButtonsGoToTheNextWholeZoomLevel() {
        val plus = Offset(view.width - 32f, view.height - 104f)
        val minus = Offset(view.width - 32f, view.height - 32f)
        state.camera = camera.copy(zoom = 13.3)
        save("zoom-buttons", frame())
        window.touch(plus)
        repeat(30) { frame() }
        assertEquals(14.0, state.camera.zoom)
        assertEquals(camera.x, state.camera.x, 1e-12)
        // Quick taps count one by one
        repeat(3) {
            window.touch(minus)
            frame()
        }
        repeat(30) { frame() }
        assertEquals(11.0, state.camera.zoom)
        state.camera = camera.copy(zoom = Camera.MAX_ZOOM)
        frame()
        window.touch(plus)
        repeat(30) { frame() }
        assertEquals(Camera.MAX_ZOOM, state.camera.zoom)
        assertEquals(emptyList(), opened)
    }
}
