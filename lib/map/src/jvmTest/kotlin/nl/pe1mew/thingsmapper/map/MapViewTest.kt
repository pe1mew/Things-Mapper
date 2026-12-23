// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import nl.pe1mew.thingsmapper.core.LevelClass
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** TC-MA-11, TC-MA-12, TC-MA-15: the drawn map, by the colour of its pixels. */
class MapViewTest {
    private val view = Viewport(400, 300)
    private val camera = Camera.at(52.0, 5.0, 13.0, view)
    private val scene = MapScene()

    private fun lat(py: Int) = WebMercator.lat(camera.worldY(0.0, py.toDouble()))

    private fun lon(px: Int) = WebMercator.lon(camera.worldX(px.toDouble(), 0.0))

    private fun point(
        px: Int,
        py: Int,
        level: LevelClass,
        look: PointLook = PointLook.LIVE,
        provisional: Boolean = false,
    ) = scene.addPoint(lat(py), lon(px), level, look, provisional)

    private fun draw(
        name: String,
        colours: MapColours = MapColours.DAY,
        state: MapState = MapState(scene, camera),
        change: () -> Unit = {},
    ): Bitmap {
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) {
                MapView(state, { null }, Modifier.fillMaxSize(), colours)
            }

        fun settled(): Image {
            var image = window.render()
            repeat(200) {
                if (state.sharp?.scene?.version == scene.version && it > 2) return image
                Thread.sleep(5)
                image = window.render(it * 16_000_000L)
            }
            error("the picture of lines and points did not come")
        }
        settled()
        change()
        state.changed()
        val image = settled()
        window.close()
        File("build/map-images")
            .apply { mkdirs() }
            .resolve("$name.png")
            .writeBytes(checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes)
        return Bitmap.makeFromImage(image)
    }

    private fun Bitmap.rgb(
        x: Int,
        y: Int,
    ) = getColor(x, y) and 0xFFFFFF

    @Test
    fun everyLevelHasTheColourOfTheLegendByDayAndByNight() {
        LevelClass.entries.forEachIndexed { i, level ->
            PointLook.entries.forEachIndexed { j, look -> point(40 + 50 * i, 40 + 60 * j, level, look) }
        }
        for (colours in MapColours.entries) {
            val image = draw("looks-${colours.name.lowercase()}", colours)
            LevelClass.entries.forEachIndexed { i, level ->
                assertEquals(level.rgb, image.rgb(45 + 50 * i, 160), "$level by Packet Broker only")
                assertEquals(level.rgb, image.rgb(40 + 50 * i, 40), "$level live")
                assertEquals(level.rgb, image.rgb(40 + 50 * i, 100), "$level late")
                assertEquals(0, image.getColor(40 + 50 * i, 160) ushr 24, "$level by Packet Broker only is a ring")
                assertEquals(level.rgb, image.rgb(40 + 50 * i, 220), "$level of an earlier session")
            }
        }
    }

    /** TC-MA-12: gateways are drawn below points. */
    @Test
    fun aGatewayDoesNotHideAPoint() {
        val gateway = scene.addGateway(lat(150), lon(200))
        point(200, 150, LevelClass.GREEN)
        scene.latest(mapOf(gateway to LevelClass.RED))
        val image = draw("gateway-and-point")
        assertEquals(LevelClass.GREEN.rgb, image.rgb(200, 150))
    }

    @Test
    fun aNewerPointCoversAnOlderOne() {
        point(200, 150, LevelClass.RED)
        point(200, 150, LevelClass.CYAN)
        point(200, 150, LevelClass.BLUE, PointLook.EARLIER_SESSION)
        assertEquals(LevelClass.CYAN.rgb, draw("newer-over-older").rgb(200, 150))
    }

    /** TC-MA-11, TC-MA-15: a settled point moves, and its line with it. */
    @Test
    fun aSettledPointTakesItsLineAlong() {
        val gateway = scene.addGateway(lat(250), lon(200))
        val moving = point(100, 50, LevelClass.RED, provisional = true)
        scene.addLine(moving, gateway, LevelClass.RED)
        val image = draw("settled") { scene.settle(moving, lat(50), lon(200)) }
        assertEquals(LevelClass.RED.rgb, image.rgb(200, 50))
        assertEquals(LevelClass.RED.rgb, (199..200).maxOf { image.rgb(it, 150) })
        assertEquals(0, image.getColor(100, 50) ushr 24)
        assertEquals(0, image.getColor(150, 150) ushr 24)
    }

    /** TC-MA-15. */
    @Test
    fun aProvisionalPointIsPaleAndHasTheRing() {
        point(200, 150, LevelClass.GREEN, provisional = true)
        val image = draw("provisional")
        assertNotEquals(255, image.getColor(200, 150) ushr 24)
        assertEquals(0x1B1F23, image.rgb(200, 140))
    }

    /** TC-P-03: a map that keeps moving shows its points everywhere, not only where the sharp picture reaches. */
    @Test
    fun aMovingMapIsCoveredByADraft() {
        point(900, 150, LevelClass.GREEN)
        val state = MapState(scene, camera)
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) { MapView(state, { null }, Modifier.fillMaxSize()) }
        var time = 0L

        fun frame() = window.render(time).also { time += 16_000_000L }
        waitFor { frame().let { state.sharp != null } }
        val sharp = state.sharp
        val drawings = state.drawings
        // 700 px to the right, without a rest
        repeat(140) {
            state.camera = state.camera.panned(-5.0, 0.0)
            frame()
            waitFor { state.keepMoving().also { frame() }.covered == 1.0 }
        }
        assertEquals(sharp, state.sharp, "the sharp picture waits for a rest")
        assertEquals(LevelClass.GREEN.rgb, Bitmap.makeFromImage(frame()).rgb(200, 150))
        assertTrue(state.drawings - drawings in 1..9, "${state.drawings - drawings} drafts for 700 px")
        // Then the sharp one comes
        waitFor { frame().let { state.sharp != sharp } }
        assertEquals(1, state.shown().size)
        window.close()
    }

    /** The draft lies around the sharp picture without a gap and without covering it. */
    @Test
    fun theDraftContinuesTheSharpPicture() {
        val gateway = scene.addGateway(lat(150), lon(700))
        scene.addLine(point(0, 150, LevelClass.RED), gateway, LevelClass.RED)
        val state = MapState(scene, camera)
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) { MapView(state, { null }, Modifier.fillMaxSize()) }
        var time = 0L

        fun frame() = window.render(time).also { time += 16_000_000L }
        waitFor { frame().let { state.sharp?.share(state.camera) == 1.0 } }
        repeat(40) {
            state.camera = state.camera.panned(-5.0, 0.0)
            frame()
        }
        waitFor { state.keepMoving().also { frame() }.covered == 1.0 }
        assertEquals(2, state.shown().size)
        val image = Bitmap.makeFromImage(frame())
        for (x in 0..<view.width) {
            // A smooth line may lie half on one row of pixels and half on the next
            val opacity = (148..152).sumOf { image.getColor(x, it) ushr 24 }
            assertTrue(opacity in 230..280, "opacity $opacity at $x")
        }
        window.close()
    }

    /** Too little to see, but the map does not rest however long a slow computer needs. */
    private fun MapState.keepMoving() = apply { camera = camera.panned(-1e-4, 0.0) }

    private fun waitFor(condition: () -> Boolean) {
        repeat(1000) {
            if (condition()) return
            Thread.sleep(2)
        }
        error("did not happen")
    }

    @Test
    fun hiddenLayersAreNotDrawn() {
        val gateway = scene.addGateway(lat(250), lon(200))
        scene.addLine(point(200, 50, LevelClass.RED), gateway, LevelClass.RED)
        val state =
            MapState(
                scene,
                camera,
            ).apply { layers = MapLayers(points = false, lines = false, gateways = false) }
        val image = draw("hidden", state = state)
        listOf(50, 40, 150, 250).forEach { assertEquals(0, image.getColor(200, it) ushr 24, "at $it") }
    }
}
