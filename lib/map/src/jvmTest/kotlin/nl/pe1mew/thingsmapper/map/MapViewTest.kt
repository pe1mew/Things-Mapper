// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.TileAnswer
import nl.pe1mew.thingsmapper.core.TilePort
import nl.pe1mew.thingsmapper.core.TileValidators
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** TC-MA-11, TC-MA-12, TC-MA-15: the drawn map, by the colour of its pixels. */
class MapViewTest {
    private val view = Viewport(400, 300)
    private val camera = Camera.at(52.0, 5.0, 13.0, view)
    private val scene = MapScene()

    /** Compose draws into pictures only after a window of it has been made. */
    @BeforeTest
    fun prepareCompose() = ImageComposeScene(1, 1).close()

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
            repeat(2000) {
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

    /** Scaling a picture costs time in every frame. */
    @Test
    fun afterZoomingTheDraftGetsTheZoomOfTheMap() {
        point(200, 150, LevelClass.GREEN)
        val state = MapState(scene, camera)
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) { MapView(state, { null }, Modifier.fillMaxSize()) }
        var time = 0L

        fun frame() = window.render(time).also { time += 16_000_000L }
        waitFor { frame().let { state.sharp?.share(state.camera) == 1.0 } }
        repeat(30) {
            state.camera = state.camera.zoomed(state.camera.zoom - 0.01, 200.0, 150.0)
            frame()
        }
        waitFor {
            state
                .keepMoving()
                .also { frame() }
                .draft
                ?.isAtZoomOf(state.camera) == true
        }
        assertEquals(listOf(state.draft), state.shown(), "the scaled sharp picture is not drawn as well")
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

    /** The map as a frame shows it: with this picture and with what is drawn on top of it. */
    private fun frame(picture: Overlay): ImageBitmap {
        val state = MapState(scene, camera).apply { sharp = picture }
        return ImageBitmap(view.width, view.height).also {
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(it), Size(400f, 300f)) {
                drawPictures(state.shown(), camera)
                drawNewer(state, symbols)
            }
        }
    }

    private val symbols by lazy { Symbols(MapColours.DAY, 1f) }

    private fun picture() = OverlayPainter(symbols).paint(scene.snapshot(), camera)

    /** TC-MA-11, 12, 15: with little news the old picture is kept, and the map looks as with a new one. */
    @Test
    fun newsOnTopOfAnOldPictureLooksLikeANewPicture() {
        val gateways =
            listOf(200 to 150, 206 to 153, 1 to 100, 300 to 299).map { (x, y) ->
                scene.addGateway(lat(y), lon(x))
            }
        point(198, 148, LevelClass.RED)
        point(205, 150, LevelClass.BLUE, PointLook.EARLIER_SESSION)
        point(4, 100, LevelClass.CYAN)
        val moving = point(60, 40, LevelClass.ORANGE, provisional = true)
        scene.addLine(moving, gateways[0], LevelClass.ORANGE)
        scene.latest(mapOf(gateways[1] to LevelClass.BLUE))
        val old = picture()

        scene.latest(gateways.associateWith { LevelClass.GREEN } - gateways[1])
        scene.settle(moving, lat(60), lon(60))
        scene.addLine(point(350, 40, LevelClass.RED), gateways[0], LevelClass.RED)
        scene.addLine(0, gateways[3], LevelClass.CYAN)
        val new = picture()
        assertTrue(old.isFresh(scene.current(), MapLayers()))

        val expected = frame(new).toPixelMap()
        val actual = frame(old).toPixelMap()
        // Smooth edges are drawn over the old ones, which makes them a little less transparent
        val pixels = (0..<view.width).flatMap { x -> (0..<view.height).map { y -> x to y } }
        val clear = pixels.filter { (x, y) -> expected[x, y].alpha.let { it == 0f || it == 1f } }
        val different = clear.filter { (x, y) -> expected[x, y] != actual[x, y] }
        // The new line of the first point begins on top of that point
        assertEquals(emptyList(), different.filterNot { (x, y) -> x in 190..206 && y in 140..156 })
        assertTrue(different.size < 20, "$different")
    }

    @Test
    fun aPictureThatMissesTooMuchIsDrawnAgain() {
        val first = point(200, 150, LevelClass.RED)
        val old = picture()
        repeat(MOST_MISSING) { point(it, 20, LevelClass.RED) }
        assertTrue(old.isFresh(scene.current(), MapLayers()))
        assertFalse(old.isFresh(scene.current(), MapLayers(lines = false)))
        point(60, 20, LevelClass.RED)
        assertFalse(old.isFresh(scene.current(), MapLayers()))
        val new = picture()
        scene.settle(first, lat(100), lon(100))
        assertFalse(new.isFresh(scene.current(), MapLayers()), "a settled point moved")
    }

    private fun plainTile(argb: Int): ImageBitmap =
        ImageBitmap(
            256,
            256,
        ).also { Canvas(it).drawRect(Rect(0f, 0f, 256f, 256f), Paint().apply { color = Color(argb) }) }

    private fun drawTiles(tiles: TileImages): Bitmap {
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) {
                MapView(MapState(scene, camera), tiles, Modifier.fillMaxSize())
            }
        return Bitmap.makeFromImage(window.render()).also { window.close() }
    }

    /** TC-MA-04: a tile that is not there yet shows what other zoom levels have of its place. */
    @Test
    fun aMissingTileIsShownFromOtherZoomLevels() {
        val centre = camera.wantedTiles { null }.first()
        val blue = plainTile(0xFF0000FF.toInt())
        val green = plainTile(0xFF00FF00.toInt())
        // The place of this tile on the map
        val side = camera.scale / (1 shl centre.z)
        val left = (view.width / 2 + centre.x * side - camera.x * camera.scale).toInt()
        val top = (view.height / 2 + centre.y * side - camera.y * camera.scale).toInt()

        fun inTile(
            image: Bitmap,
            x: Int,
            y: Int,
        ) = image.getColor((left + x).coerceIn(1, view.width - 2), (top + y).coerceIn(1, view.height - 2))
        val coarse = TileId(centre.z - 2, centre.x shr 2, centre.y shr 2)
        // Red only where the coarse tile has the place of this one
        Canvas(blue).drawRect(
            Rect(Offset((centre.x and 3) * 64f, (centre.y and 3) * 64f), Size(64f, 64f)),
            Paint().apply { color = Color.Red },
        )
        assertEquals(0xFFFF0000.toInt(), inTile(drawTiles { if (it == coarse) blue else null }, 128, 128))
        val fine = TileId(centre.z + 1, 2 * centre.x + 1, 2 * centre.y + 1)
        val both =
            drawTiles {
                if (it == coarse) {
                    blue
                } else if (it == fine) {
                    green
                } else {
                    null
                }
            }
        assertEquals(0xFF00FF00.toInt(), inTile(both, 140, 140))
        assertEquals(0xFFFF0000.toInt(), inTile(both, 110, 110))
        assertEquals(0, drawTiles { null }.getColor(200, 150))
    }

    /** From the answer of the server to the pixels on the screen. */
    @Test
    fun aDownloadedTileIsOnTheMap() {
        val png = checkNotNull(Image.makeFromBitmap(plainTile(0xFFFF0000.toInt()).asSkiaBitmap()).encodeToData()).bytes
        assertEquals(0xFFFF0000.toInt(), checkNotNull(decodeTile(png)).asSkiaBitmap().getColor(100, 100))
        val port =
            object : TilePort {
                override suspend fun get(
                    url: String,
                    validators: TileValidators,
                ) = TileAnswer.Tile(png, validators, null)
            }
        val clock =
            object : Clock {
                override fun now() = EpochNanos(System.currentTimeMillis() * 1_000_000)

                override fun monotonicNanos() = System.nanoTime()
            }
        val tiles = TileLoader(TileSource.OPEN_STREET_MAP, port, null, clock)
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) {
                MapView(remember { MapState(scene, camera) }, tiles, Modifier.fillMaxSize())
            }
        var time = 0L
        waitFor {
            time += 16_000_000L
            Bitmap.makeFromImage(window.render(time)).getColor(200, 150) == 0xFFFF0000.toInt()
        }
        window.close()
    }

    @Test
    fun theTilesOfTheCentreComeFirst() {
        val tiles = camera.wantedTiles { null }
        assertEquals(camera.visibleTiles().map { it.id }.toSet(), tiles.toSet())
        val n = 1 shl tiles.first().z
        assertEquals(TileId(13, (camera.x * n).toInt(), (camera.y * n).toInt()), tiles.first())
        val fromFive =
            object : TileImages {
                override val zooms = 9..12

                override fun image(id: TileId) = null
            }
        assertEquals(setOf(12), camera.wantedTiles(fromFive).map { it.z }.toSet())
        assertEquals(emptyList(), camera.copy(zoom = 2.0).wantedTiles(fromFive), "hundreds of tiles for one look")
    }

    @Test
    fun onlyAPictureOfTheSizeOfATileIsDecoded() {
        fun png(side: Int) =
            checkNotNull(Image.makeFromBitmap(ImageBitmap(side, side).asSkiaBitmap()).encodeToData()).bytes
        assertEquals(256, decodeTile(png(256))?.width)
        assertNull(decodeTile(png(MOST_TILE_SIDE + 1)))
        assertNull(decodeTile("<html>log in".encodeToByteArray()))
        assertNull(decodeTile(byteArrayOf()))
    }

    /** A picture is large, and the garbage collector does not see that. */
    @Test
    fun aPictureThatIsReplacedIsReleased() {
        val state = MapState(scene, camera)
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) { MapView(state, { null }, Modifier.fillMaxSize()) }
        var time = 0L

        fun frame() = window.render(time).also { time += 16_000_000L }
        waitFor { frame().let { state.sharp?.share(state.camera) == 1.0 } }
        val old = checkNotNull(state.sharp)
        state.layers = MapLayers(lines = false)
        waitFor { frame().let { state.sharp !== old } }
        waitFor { frame().let { old.image.asSkiaBitmap().isClosed } }
        assertFalse(checkNotNull(state.sharp).image.asSkiaBitmap().isClosed)
        frame()
        window.close()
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
