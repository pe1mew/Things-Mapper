// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.testing.Golden
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/**
 * TC-MA-11, TC-MA-12, TC-MA-15: the whole map looks as in the pictures of `src/jvmTest/resources/golden`, which the
 * maintainer has approved. After a wanted change draw them again with `-Pgolden=update` and look at each of them.
 */
class GoldenTest : MapImageTest() {
    private val styles = mapOf("day" to MapStyle.STANDARD, "night" to MapStyle.NIGHT)

    /** Every colour and look of the points, lines and gateways, a provisional point and the own position. */
    @Test
    fun everySymbolLooksAsApproved() {
        val state = everySymbol(camera)
        for ((name, style) in styles) Golden.compare("symbols-$name", draw("symbols-$name", style, state, Tiles(style)))
    }

    @Test
    fun aDisplayWithManyPixelsLooksAsApproved() {
        val state = everySymbol(camera.copy(viewport = Viewport(1000, 750, density = 2.5f)))
        for ((name, style) in styles) {
            Golden.compare("symbols-phone-$name", draw("symbols-phone-$name", style, state, Tiles(style)))
        }
    }

    /** Three gateways at one place with a point on them, spread at street level and one symbol further away. */
    @Test
    fun gatewaysLookAsApproved() {
        val near = Camera.at(52.0, 5.0, 17.0, view)
        val at = { px: Int, py: Int -> near.worldX(px.toDouble(), 0.0) to near.worldY(0.0, py.toDouble()) }
        val place = at(200, 150).let { (x, y) -> WebMercator.lat(y) to WebMercator.lon(x) }
        val three = List(3) { scene.addGateway(place.first, place.second, listOf("gw-harbour", "gw-church", "")[it]) }
        scene.addPoint(place.first, place.second, LevelClass.GREEN)
        scene.latest(mapOf(three[1] to LevelClass.ORANGE, three[2] to LevelClass.RED))
        val names = listOf(IntRect(209, 128, 310, 144), IntRect(221, 144, 310, 172))
        for ((name, style) in styles) {
            val spread = draw("gateways-near-$name", style, MapState(scene, near), Tiles(style))
            Golden.compare("gateways-near-$name", spread, names)
            // Without the point, which lies on top of the symbol
            val far = MapState(scene, near.copy(zoom = 12.0)).apply { layers = MapLayers(points = false) }
            val group = draw("gateways-far-$name", style, far, Tiles(style))
            Golden.compare("gateways-far-$name", group, listOf(IntRect(202, 130, 224, 148)))
        }
    }

    /** TC-MA-21: below lines, gateways and points, with round bends, and with a gap where no position was known. */
    @Test
    fun theTrackLooksAsApproved() {
        val state = everySymbol(camera)
        var second = 0
        val travel = { x: Double, y: Double ->
            val time = EpochNanos(second++ * 1_000_000_000L)
            scene.travel(lat(y.toInt()), lon(x.toInt()), time, 15.seconds)
        }
        // Along the points, around a bend, through a tunnel and past the gateways
        for (i in 0..30) travel(20.0 + 9 * i, 60.0 + 25 * sin(i / 3.0))
        for (i in 0..20) travel(290 + 60 * sin(i * PI / 20), 145 - 60 * cos(i * PI / 20))
        second += 60
        for (i in 0..30) travel(200.0 - 6 * i, 205.0 + 2 * i)
        for ((name, style) in styles) Golden.compare("track-$name", draw("track-$name", style, state, Tiles(style)))
    }

    /** TC-MA-19: symbols and ids stay upright, the tiles turn along without gaps, the arrow points up. */
    @Test
    fun aTurnedMapLooksAsApproved() {
        val state = everySymbol(camera)
        scene.addGateway(lat(100), lon(290), "gw-church")
        state.position = state.position?.copy(lat = lat(215), lon = lon(215))
        state.camera = state.camera.copy(rotationDeg = -45.0)
        val names = listOf(IntRect(236, 44, 302, 62))
        for ((name, style) in styles) {
            Golden.compare("turned-$name", draw("turned-$name", style, state, Tiles(style)), names)
        }
    }

    /** What stands in for the sharp picture while the map moves. */
    @Test
    fun aMovingMapLooksAsApproved() {
        val state = everySymbol(camera)
        for ((name, style) in styles) {
            val symbols = Symbols(style.colours, 1f)
            val draft = OverlayPainter(symbols, draft = true).paint(scene.snapshot(), camera)
            val image = ImageBitmap(view.width, view.height)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(400f, 300f)) {
                drawRect(style.ground)
                drawPictures(listOf(draft), state.camera)
            }
            Golden.compare("moving-$name", image.asSkiaBitmap())
        }
    }

    private fun everySymbol(camera: Camera): MapState {
        val column = { i: Int -> 35 + 45 * i }
        val gateways = LevelClass.entries.indices.map { scene.addGateway(lat(270), lon(column(it))) }
        scene.addGateway(lat(270), lon(365))
        LevelClass.entries.forEachIndexed { i, level ->
            PointLook.entries.forEachIndexed { j, look -> point(column(i), 25 + 35 * j, level, look) }
            // It comes at another place first, and its line goes along when it settles
            val point = point(200, 220, level, PointLook.LATE, provisional = true)
            scene.addLine(point, gateways[(i + 1) % gateways.size], level)
            scene.settle(point, lat(170), lon(column(i)))
        }
        scene.slide(scale = 0f)
        scene.latest(gateways.zip(LevelClass.entries).toMap())
        val provisional = point(365, 130, LevelClass.GREEN, provisional = true)
        scene.addLine(provisional, gateways.last(), LevelClass.GREEN)
        return MapState(scene, camera).apply {
            following.stop()
            position = Fix(EpochNanos(0), lat(60), lon(365), PositionLabel.GPS, accuracyM = 280.0, bearing = 45.0)
        }
    }

    /** The same made-up tile everywhere: a park, water and streets. */
    private class Tiles(
        override val style: MapStyle,
    ) : TileImages {
        override val attribution: Attribution? = null
        private val tile = style.applyTo(draw())

        override fun image(id: TileId): ImageBitmap = tile

        private fun draw(): ImageBitmap {
            val image = ImageBitmap(TILE_SIZE, TILE_SIZE)
            val canvas = Canvas(image)
            val area = { rect: Rect, rgb: Long -> canvas.drawRect(rect, Paint().apply { color = Color(rgb) }) }
            area(Rect(0f, 0f, 256f, 256f), 0xFFF2EFE9)
            area(Rect(20f, 20f, 110f, 90f), 0xFFC8E6B0)
            area(Rect(150f, 130f, 256f, 200f), 0xFFAAD3DF)
            val street = Paint().apply { strokeWidth = 6f }
            for ((at, rgb) in listOf(120f to 0xFFFFFFFF, 230f to 0xFFF9D06B)) {
                street.color = Color(rgb)
                canvas.drawLine(Offset(at, 0f), Offset(at, 256f), street)
                canvas.drawLine(Offset(0f, at), Offset(256f, at), street)
            }
            return image
        }
    }
}
