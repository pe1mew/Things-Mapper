// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.PositionLabel
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals

/** Of 255: smoothed edges are rounded. */
private const val ALMOST_FULL = 250

/** REQ-F-200, TC-MA-19: a map that does not have north up. */
class TurnTest : MapImageTest() {
    private val red = 0xFF0000
    private val redTile by lazy {
        ImageBitmap(TILE_SIZE, TILE_SIZE).also {
            androidx.compose.ui.graphics
                .Canvas(
                    it,
                ).drawRect(Rect(0f, 0f, 256f, 256f), Paint().apply { color = Color.Red })
        }
    }

    @Test
    fun theGroundDoesNotShineThroughBetweenTiles() {
        for (turn in listOf(7.0, 45.0, 200.0)) {
            for (zoom in listOf(13.0, 13.4)) {
                val camera = camera.copy(rotationDeg = turn, zoom = zoom)
                val map = draw("turned-tiles", state = MapState(scene, camera), tiles = { redTile })
                // Nothing is drawn under the tiles, so a gap is one that can be seen through
                val gaps = (0..<300).sumOf { y -> (0..<400).count { x -> (map.getColor(x, y) ushr 24) < ALMOST_FULL } }
                assertEquals(0, gaps, "turned by $turn at zoom $zoom")
            }
        }
    }

    @Test
    fun aTapFindsTheGatewayWhereItIsDrawn() {
        val gateway = scene.addGateway(lat(150), lon(300))
        val state = MapState(scene, camera.copy(rotationDeg = 90.0))
        val tapped = mutableListOf<Int>()
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) {
                MapView(state, NoTiles(MapStyle.STANDARD), Modifier.fillMaxSize(), onGateway = { tapped += it })
            }
        var frame = 0L
        val frames = { count: Int -> repeat(count) { window.render(16_000_000L * frame++).also { Thread.sleep(2) } } }
        frames(5)
        // East of the centre is below it now
        window.touch(Offset(200f, 250f))
        frames(40)
        window.touch(Offset(300f, 150f))
        frames(40)
        window.close()
        assertEquals(listOf(gateway), tapped)
    }

    /** In the first frame after a bend, before the next picture is there, and far from where the drive began. */
    @Test
    fun pointsStayOnTheMapInABend() =
        runBlocking {
            val state = MapState(scene, camera)
            state.following.turns = true
            for (px in 200..2200 step 50) point(px + 60, 150, LevelClass.RED)
            val here = coroutineContext.minusKey(Job)
            val window =
                ImageComposeScene(view.width, view.height, Density(1f), here) {
                    MapView(state, NoTiles(MapStyle.STANDARD), Modifier.fillMaxSize())
                }
            var frame = 0L
            for (px in 200..2200 step 50) {
                state.position = fix(px, 0.0)
                do {
                    window.render(16_000_000L * frame++)
                    delay(2)
                } while (state.misses())
            }
            state.position = fix(2200, 270.0)
            val map = Bitmap.makeFromImage(window.render(16_000_000L * frame).also { save("turned-bend", it) })
            window.close()
            assertEquals(90.0, state.camera.rotationDeg)
            assertEquals(red, map.rgb(200, 210), "what was at the right is below now")
        }

    private fun fix(
        px: Int,
        bearing: Double,
    ) = Fix(EpochNanos(0), lat(150), lon(px), PositionLabel.GPS, bearing = bearing, speed = 10.0)
}
