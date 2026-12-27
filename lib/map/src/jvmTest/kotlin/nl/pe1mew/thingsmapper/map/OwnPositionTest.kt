// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.scene.ComposeScenePointer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.PositionLabel
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private const val OWN = 0x0E7C86
private const val OWN_AT_NIGHT = 0x5FD3D9

/** REQ-F-060: the own position on the map, and the map that follows it. */
class OwnPositionTest : MapImageTest() {
    private fun fix(
        px: Int,
        py: Int,
        bearing: Double? = null,
        accuracyM: Double? = null,
    ) = Fix(EpochNanos(0), lat(py), lon(px), PositionLabel.GPS, accuracyM = accuracyM, bearing = bearing)

    private fun drawn(
        name: String,
        fix: Fix,
        camera: Camera = this.camera,
        style: MapStyle = MapStyle.STANDARD,
    ): Bitmap {
        val state = MapState(scene, camera)
        state.following.stop()
        state.position = fix
        return draw(name, style, state)
    }

    @Test
    fun anArrowPointsInTheDirectionOfTravel() {
        val north = drawn("own-north", fix(200, 150, bearing = 0.0))
        assertEquals(OWN, north.rgb(200, 148), "the tip")
        assertNotEquals(OWN, north.rgb(204, 150))
        assertEquals(ground and 0xFFFFFF, north.rgb(200, 158), "the notch")
        val east = drawn("own-east", fix(200, 150, bearing = 90.0))
        assertEquals(OWN, east.rgb(204, 150))
        assertEquals(ground and 0xFFFFFF, east.rgb(192, 150))
        val turned = drawn("own-turned", fix(200, 150, bearing = 0.0), camera.copy(rotationDeg = 90.0))
        assertEquals(OWN, turned.rgb(204, 150), "north is to the right")
        assertEquals(OWN_AT_NIGHT, drawn("own-night", fix(200, 150, 0.0), style = MapStyle.NIGHT).rgb(200, 148))
    }

    @Test
    fun withoutADirectionThereIsADotAndNoGatewayOrPointHidesIt() {
        point(200, 150, LevelClass.RED)
        scene.addGateway(lat(150), lon(200))
        val map = drawn("own-dot", fix(200, 150))
        assertEquals(OWN, map.rgb(200, 150))
        assertEquals(OWN, map.rgb(205, 150))
        assertTrue(map.rgb(207, 150) and 0xFF > 0xD0, "a light edge")
    }

    @Test
    fun theCircleIsAsWideAsThePositionIsUncertain() {
        // At this zoom and latitude a pixel is 11.77 m
        val map = drawn("own-circle", fix(200, 150, accuracyM = 706.0))
        assertNotEquals(ground and 0xFFFFFF, map.rgb(200 + 58, 150))
        assertEquals(ground and 0xFFFFFF, map.rgb(200 + 62, 150))
        assertNotEquals(ground and 0xFFFFFF, map.rgb(200, 150 - 58))
        val exact = drawn("own-exact", fix(200, 150, accuracyM = 100.0))
        assertEquals(ground and 0xFFFFFF, exact.rgb(200 + 9, 150), "a circle under the dot is left out")
    }

    /** TC-PO-22: a dot would look exact. */
    @Test
    fun anApproximatePositionIsACircleWithoutADot() {
        val map = drawn("own-approximate", fix(200, 150, accuracyM = 706.0).copy(source = PositionLabel.NETWORK))
        assertEquals(map.rgb(200 + 20, 150), map.rgb(200, 150))
        assertNotEquals(ground and 0xFFFFFF, map.rgb(200, 150))
        assertTrue((58..61).minOf { map.rgb(200 + it, 150) and 0xFF0000 } < 0x600000, "a clear edge")
        assertEquals(ground and 0xFFFFFF, map.rgb(200 + 64, 150))
    }

    /** On the kiosk the indicators stand beside the map. */
    @Test
    fun nothingIsDrawnBesideTheMap() {
        val state = MapState(scene, camera)
        point(10, 150, LevelClass.RED)
        scene.addGateway(lat(150), lon(390))
        scene.addLine(0, 0, LevelClass.RED)
        state.position = fix(200, 150, accuracyM = 5000.0)
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) {
                Box(Modifier.fillMaxSize().background(Color.Magenta)) {
                    MapView(state, NoTiles(MapStyle.STANDARD), Modifier.offset(100.dp, 50.dp).size(200.dp, 150.dp))
                }
            }
        repeat(400) {
            window.render(it * 16_000_000L)
            if (state.sharp == null) Thread.sleep(5)
        }
        val image = window.render(400 * 16_000_000L)
        window.close()
        save("own-beside", image)
        val map = Bitmap.makeFromImage(image)
        for ((x, y) in listOf(
            98 to 125,
            302 to 125,
            200 to 48,
            200 to 202,
        )) {
            assertEquals(0xFF00FF, map.rgb(x, y), "$x $y")
        }
        assertNotEquals(0xFF00FF, map.rgb(102, 125))
    }

    private class Window(
        val state: MapState,
        view: Viewport,
    ) {
        private var time = 0L
        val scene =
            ImageComposeScene(view.width, view.height, Density(1f)) {
                Box(Modifier.fillMaxSize()) {
                    MapView(state, NoTiles(MapStyle.STANDARD), Modifier.fillMaxSize())
                    RecentreButton(state, "back", Modifier.align(Alignment.BottomEnd))
                }
            }

        fun frame() = scene.render(time).also { time += 16_000_000L }

        @OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
        fun fingers(
            type: PointerEventType,
            vararg places: Triple<Float, Float, Boolean>,
        ) {
            val pointers =
                places.mapIndexed { i, (x, y, isDown) ->
                    ComposeScenePointer(PointerId(i.toLong()), Offset(x, y), isDown, PointerType.Touch)
                }
            scene.sendPointerEvent(type, pointers, timeMillis = time / 1_000_000)
            frame()
        }
    }

    /** TC-MA-07. */
    @Test
    fun aDragEndsFollowingAndTheControlResumesIt() {
        val state = MapState(scene, camera)
        val window = Window(state, view)
        val control = Offset(view.width - 24f, view.height - 24f)
        state.position = fix(210, 150)
        window.frame()
        val before = state.camera
        window.scene.touch(control)
        window.frame()
        assertEquals(before, state.camera, "no control while the map follows")
        window.scene.touch(Offset(100f, 100f), Offset(200f, 100f))
        assertFalse(state.following.isOn)
        save("own-recentre", window.frame())
        val away = state.camera
        state.position = fix(220, 150)
        assertEquals(away, state.camera)
        window.scene.touch(control)
        window.frame()
        assertTrue(state.following.isOn)
        assertEquals(WebMercator.x(lon(220)), state.camera.x)
        // The wheel zooms and the map still follows
        window.scene.sendPointerEvent(PointerEventType.Scroll, Offset(10f, 10f), scrollDelta = Offset(0f, -2f))
        window.frame()
        assertEquals(14.0, state.camera.zoom)
        assertEquals(WebMercator.x(lon(220)), state.camera.x)
        window.scene.close()
    }

    @Test
    fun twoFingersZoomAMapThatStillFollows() {
        val state = MapState(scene, camera)
        val window = Window(state, view)
        state.position = fix(200, 150)
        window.frame()
        window.fingers(PointerEventType.Press, Triple(100f, 150f, true))
        window.fingers(PointerEventType.Press, Triple(100f, 150f, true), Triple(200f, 150f, true))
        for (i in 1..10) {
            val apart = Triple(200f + 10 * i, 150f, true)
            window.fingers(PointerEventType.Move, Triple(100f - 4 * i, 150f, true), apart)
        }
        window.fingers(PointerEventType.Release, Triple(60f, 150f, true), Triple(300f, 150f, false))
        // The last finger leaves the screen a little later, and not quite at the same place
        for (i in 1..5) window.fingers(PointerEventType.Move, Triple(60f + 5 * i, 150f, true))
        window.fingers(PointerEventType.Release, Triple(85f, 150f, false))
        assertTrue(state.camera.zoom > 13.5, "${state.camera.zoom}")
        assertTrue(state.following.isOn)
        assertEquals(WebMercator.x(lon(200)), state.camera.x, 1e-12)
        // The next finger drags
        window.fingers(PointerEventType.Press, Triple(100f, 150f, true))
        for (i in 1..8) window.fingers(PointerEventType.Move, Triple(100f + 10 * i, 150f, true))
        window.fingers(PointerEventType.Release, Triple(180f, 150f, false))
        assertFalse(state.following.isOn)
        window.scene.close()
    }

    @Test
    fun aTapOnAGroupOfGatewaysLeadsAwayFromThePosition() {
        repeat(3) { scene.addGateway(lat(100), lon(100 + it)) }
        val state = MapState(scene, camera)
        val window = Window(state, view)
        state.position = fix(200, 150)
        window.frame()
        window.scene.touch(Offset(101f, 100f))
        repeat(40) { window.frame() }
        assertTrue(state.camera.zoom > 13)
        assertFalse(state.following.isOn)
        window.scene.close()
    }

    /** The coarse picture, which is for drags and zooming, is not drawn again for new points while following. */
    @Test
    fun aMapThatFollowsNeedsNoDraft() {
        val state = MapState(scene, camera)
        val window = Window(state, view)
        point(200, 150, LevelClass.GREEN)
        state.position = fix(200, 150)
        repeat(400) {
            window.frame()
            if (state.sharp == null) Thread.sleep(5)
        }
        val draft = state.draft
        for (i in 1..10) {
            repeat(10) { point(200 + 7 * i, 100 + it, LevelClass.RED) }
            state.changed()
            state.position = fix(200 + 7 * i, 150)
            repeat(12) {
                window.frame()
                Thread.sleep(2)
            }
        }
        assertTrue(state.draft === draft)
        window.scene.close()
    }

    /** With the size of a step at 100 km/h and street level. */
    @Test
    fun followingNeedsFewPictures() {
        for (i in 0 until 200) point(i * 2, 150, LevelClass.GREEN)
        val state = MapState(scene, camera)
        val window = Window(state, view)
        state.position = fix(200, 150)
        repeat(400) {
            window.frame()
            if (state.sharp == null) Thread.sleep(5)
        }
        val before = state.drawings
        for (i in 1..20) {
            state.position = fix(200 + 7 * i, 150)
            repeat(12) {
                window.frame()
                Thread.sleep(2)
            }
            assertTrue(state.rests)
            assertEquals(1, state.shown().size, "step $i: the sharp picture is always there in time")
        }
        // 140 pixels, with 80 beside the map: the next one is drawn when half of them are left behind
        assertEquals(3, state.drawings - before)
        window.scene.close()
    }
}
