// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.Dispatchers
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.PositionLabel
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

/** REQ-F-060: the map glides on after a swipe, and a double tap zooms in. TC-MA-15: a point slides. */
class MotionTest : MapImageTest() {
    private val state = MapState(scene, camera)
    private val opened = mutableListOf<Int>()
    private val windows = mutableListOf<ImageComposeScene>()
    private var frames = 0L
    private var ms = 1000L

    private fun window(animations: Float = 1f): ImageComposeScene {
        val scale =
            object : MotionDurationScale {
                override val scaleFactor = animations
            }
        val window =
            ImageComposeScene(view.width, view.height, Density(1f), Dispatchers.Unconfined + scale) {
                MapView(state, NoTiles(MapStyle.STANDARD), Modifier.fillMaxSize(), onGateway = opened::add)
            }
        windows += window
        window.frames(3)
        return window
    }

    @AfterTest
    fun close() = windows.forEach { it.close() }

    private fun ImageComposeScene.frames(count: Int) = repeat(count) { render(16_000_000L * frames++) }

    private fun ImageComposeScene.mouse(
        type: PointerEventType,
        x: Float,
        after: Long,
    ) {
        ms += after
        sendPointerEvent(type, Offset(x, 150f), timeMillis = ms, button = PointerButton.Primary)
    }

    /** To the right by 100 pixels, [pause] ms between two events. */
    private fun ImageComposeScene.swipe(
        pause: Long = 10,
        held: Long = 5,
    ) {
        mouse(PointerEventType.Press, 100f, pause)
        for (i in 1..10) mouse(PointerEventType.Move, 100f + 10 * i, pause)
        mouse(PointerEventType.Release, 200f, held)
    }

    /** Pixels that the map has moved to the right. */
    private fun moved() = (state.camera.x - camera.x) * -camera.scale

    @Test
    fun theMapGlidesOnAfterASwipe() {
        val window = window()
        window.swipe()
        val atRelease = moved()
        window.frames(10)
        val early = moved()
        window.frames(200)
        val end = moved()
        // 1000 pixels a second, which becomes less by a factor e in 1/4.2 s
        assertTrue(end - atRelease in 180.0..260.0, "${end - atRelease}")
        assertTrue(early - atRelease > (end - atRelease) / 3, "it slows down")
        assertEquals(camera.y, state.camera.y, 1e-12)
        window.frames(20)
        assertEquals(end, moved())
    }

    /** A Raspberry Pi 3B that draws the map sees a finger at 15 places a second. */
    @Test
    fun aSlowComputerGlidesToo() {
        val window = window()
        window.swipe(pause = 65)
        val atRelease = moved()
        window.frames(200)
        assertTrue(moved() - atRelease in 20.0..40.0, "${moved() - atRelease}")
    }

    @Test
    fun aFingerThatStoppedDoesNotThrowTheMap() {
        val window = window()
        window.swipe(held = 300)
        val atRelease = moved()
        window.frames(50)
        assertEquals(atRelease, moved())
    }

    @Test
    fun withoutAnimationsNothingGlides() {
        val window = window(animations = 0f)
        window.swipe()
        val atRelease = moved()
        assertTrue(atRelease > 50)
        window.frames(50)
        assertEquals(atRelease, moved())
    }

    @Test
    fun aTouchStopsTheMap() {
        val window = window()
        window.swipe()
        window.frames(5)
        window.mouse(PointerEventType.Press, 100f, 10)
        val held = moved()
        window.frames(50)
        assertEquals(held, moved())
        window.mouse(PointerEventType.Release, 100f, 10)
    }

    @Test
    fun theRecentreControlEndsTheGlide() {
        val window = window()
        state.position = Fix(EpochNanos(0), lat(150), lon(200), PositionLabel.GPS)
        window.swipe()
        window.frames(5)
        assertNotEquals(camera.x, state.camera.x)
        state.following.resume()
        window.frames(50)
        assertEquals(camera.x, state.camera.x, 1e-12)
    }

    @Test
    fun aDoubleTapZoomsInAroundIt() {
        val window = window()
        val under = camera.worldX(100.0, 80.0) to camera.worldY(100.0, 80.0)
        window.touch(Offset(100f, 80f))
        window.frames(30)
        assertEquals(camera, state.camera, "one tap")
        Thread.sleep(500)
        window.touch(Offset(100f, 80f))
        window.touch(Offset(300f, 80f))
        window.frames(30)
        assertEquals(camera, state.camera, "too late, and too far away")
        window.touch(Offset(300f, 80f))
        window.frames(30)
        assertEquals(14.0, state.camera.zoom, "the second at that place")
        state.camera = camera
        window.touch(Offset(100f, 80f))
        window.touch(Offset(103f, 82f))
        window.frames(30)
        assertEquals(14.0, state.camera.zoom)
        val at = state.camera.run { screenX(under.first, under.second) to screenY(under.first, under.second) }
        assertTrue(abs(at.first - 100) < 4 && abs(at.second - 80) < 4, "$at")
    }

    @Test
    fun aDoubleTapKeepsWhatTheMapFollows() {
        val window = window()
        state.position = Fix(EpochNanos(0), lat(150), lon(200), PositionLabel.GPS)
        repeat(2) { window.touch(Offset(50f, 50f)) }
        window.frames(30)
        assertEquals(14.0, state.camera.zoom)
        assertEquals(WebMercator.x(lon(200)), state.camera.x, 1e-12)
        assertTrue(state.following.isOn)
    }

    @Test
    fun aGatewayAnswersTheFirstTap() {
        scene.addGateway(lat(150), lon(100))
        state.changed()
        val window = window()
        window.touch(Offset(100f, 150f))
        assertEquals(listOf(0), opened)
        window.touch(Offset(125f, 150f))
        window.frames(30)
        assertEquals(camera, state.camera, "a tap beside it is a first one")
        assertEquals(listOf(0), opened)
    }

    /** On its way it is seen on the way, with its line, and then the picture gets it. */
    @Test
    fun aPointIsDrawnOnItsWay() {
        val clock = TestTimeSource()
        scene.slides.clock = clock
        val gateway = scene.addGateway(lat(250), lon(200))
        val moving = point(100, 50, LevelClass.RED, provisional = true)
        scene.addLine(moving, gateway, LevelClass.RED)
        val window = window()
        repeat(400) {
            window.frames(1)
            if (state.sharp?.scene?.version != scene.version) Thread.sleep(5)
        }
        scene.settle(moving, lat(50), lon(300))
        state.changed()
        clock += 100.milliseconds
        window.frames(2)
        val image =
            org.jetbrains.skia.Bitmap
                .makeFromImage(window.render(16_000_000L * frames++))
        assertEquals(ground, image.getColor(100, 50))
        assertEquals(ground, image.getColor(300, 50))
        assertNotEquals(ground, image.getColor(200, 50))
        assertTrue((199..200).maxOf { image.shareOfRed(it, 150) } > 0.4, "its line")
        // Nothing but the slide itself asks for another frame
        window.frames(20)
        clock += 50.milliseconds
        window.frames(2)
        val later = Bitmap.makeFromImage(window.render(16_000_000L * frames++))
        assertEquals(ground, later.getColor(200, 50))
        assertNotEquals(ground, later.getColor(250, 50))
        clock += 50.milliseconds
        repeat(400) {
            window.frames(1)
            if (state.sharp?.has(moving) != true) Thread.sleep(5)
        }
        assertTrue(state.sharp?.has(moving) == true)
        val end =
            org.jetbrains.skia.Bitmap
                .makeFromImage(window.render(16_000_000L * frames++))
        assertEquals(LevelClass.RED.rgb, end.rgb(300, 50))
        assertEquals(ground, end.getColor(200, 50))
    }
}
