// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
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
        style: MapStyle = MapStyle.STANDARD,
        state: MapState = MapState(scene, camera),
        change: () -> Unit = {},
    ): Bitmap {
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) {
                MapView(state, NoTiles(style), Modifier.fillMaxSize())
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
        save(name, image)
        return Bitmap.makeFromImage(image)
    }

    private fun save(
        name: String,
        image: Image,
    ) = File("build/map-images")
        .apply { mkdirs() }
        .resolve("$name.png")
        .writeBytes(checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes)

    private class NoTiles(
        override val style: MapStyle,
        override val attribution: Attribution? = null,
    ) : TileImages {
        override fun image(id: TileId): ImageBitmap? = null
    }

    private fun Bitmap.rgb(
        x: Int,
        y: Int,
    ) = getColor(x, y) and 0xFFFFFF

    private val ground = MapStyle.STANDARD.ground.toArgb()

    /** How much of a pixel is red on the empty map, which has green of its own. */
    private fun Bitmap.shareOfRed(
        x: Int,
        y: Int,
    ) = 1 - ((getColor(x, y) shr 8) and 0xFF) / ((ground shr 8) and 0xFF).toDouble()

    @Test
    fun everyLevelHasTheColourOfTheLegendByDayAndByNight() {
        LevelClass.entries.forEachIndexed { i, level ->
            PointLook.entries.forEachIndexed { j, look -> point(40 + 50 * i, 40 + 60 * j, level, look) }
        }
        for (style in MapStyle.entries) {
            val image = draw("looks-${style.name.lowercase()}", style)
            LevelClass.entries.forEachIndexed { i, level ->
                assertEquals(level.rgb, image.rgb(45 + 50 * i, 160), "$level by Packet Broker only")
                assertEquals(level.rgb, image.rgb(40 + 50 * i, 40), "$level live")
                assertEquals(level.rgb, image.rgb(40 + 50 * i, 100), "$level late")
                assertEquals(
                    style.ground.toArgb(),
                    image.getColor(40 + 50 * i, 160),
                    "$level by Packet Broker only is a ring",
                )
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

    /** Blue and black lines would be lost on a dark map; also in a draft. */
    @Test
    fun atNightDarkLinesHaveALightEdge() {
        val levels = listOf(LevelClass.BLUE, LevelClass.UNKNOWN, LevelClass.RED, LevelClass.CYAN)

        for (style in MapStyle.entries) {
            for (draft in listOf(false, true)) {
                for (level in levels) {
                    val alone = MapScene()
                    val there = alone.addGateway(lat(150), lon(5000))
                    alone.addLine(alone.addPoint(lat(150), lon(-5000), level), there, level)
                    val lines =
                        OverlayPainter(Symbols(style.colours, 1f), MapLayers(points = false, gateways = false), draft)
                    val image = lines.paint(alone.current(), camera).image.asSkiaBitmap()
                    val x = image.width / 2
                    val column = (0..<image.height).map { Color(image.getColor(x, it)) }
                    val hasEdge = column.any { it.alpha > 0.4f && minOf(it.red, it.green, it.blue) > 0.4f }
                    val expected = style == MapStyle.NIGHT && level in levels.take(2)
                    assertEquals(expected, hasEdge, "$style, draft $draft, $level")
                }
            }
        }
    }

    /** TC-MA-11, TC-MA-15: a settled point moves, and its line with it. */
    @Test
    fun aSettledPointTakesItsLineAlong() {
        val gateway = scene.addGateway(lat(250), lon(200))
        val moving = point(100, 50, LevelClass.RED, provisional = true)
        scene.addLine(moving, gateway, LevelClass.RED)
        val image = draw("settled") { scene.settle(moving, lat(50), lon(200)) }
        assertEquals(LevelClass.RED.rgb, image.rgb(200, 50))
        assertTrue((199..200).maxOf { image.shareOfRed(it, 150) } > 0.4)
        assertEquals(ground, image.getColor(100, 50))
        assertEquals(ground, image.getColor(150, 150))
    }

    /** TC-MA-15. */
    @Test
    fun aProvisionalPointIsPaleAndHasTheRing() {
        point(200, 150, LevelClass.GREEN, provisional = true)
        val image = draw("provisional")
        assertNotEquals(LevelClass.GREEN.rgb, image.rgb(200, 150))
        assertNotEquals(ground, image.getColor(200, 150))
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
            val width = (148..152).sumOf { image.shareOfRed(x, it) }
            assertTrue(width in 0.9..1.1, "width $width at $x")
        }
        window.close()
    }

    private fun MapState.moveOn() = apply { camera = camera.panned(-5.0, 0.0) }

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
        assertTrue(old.isFresh(scene.current(), Looks()))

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
        assertTrue(old.isFresh(scene.current(), Looks()))
        assertFalse(old.isFresh(scene.current(), Looks(MapLayers(lines = false))))
        point(60, 20, LevelClass.RED)
        assertFalse(old.isFresh(scene.current(), Looks()))
        val new = picture()
        scene.settle(first, lat(100), lon(100))
        assertFalse(new.isFresh(scene.current(), Looks()), "a settled point moved")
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
        assertEquals(ground, drawTiles { null }.getColor(200, 150))
    }

    @Test
    fun beyondThePolesIsGround() {
        val blue = plainTile(0xFF0000FF.toInt())
        val north = MapState(scene, camera.copy(y = 0.0))
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) { MapView(north, { blue }, Modifier.fillMaxSize()) }
        val image = Bitmap.makeFromImage(window.render())
        assertEquals(ground, image.getColor(200, 50))
        assertEquals(0xFF0000FF.toInt(), image.getColor(200, 250))
        window.close()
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
        listOf(50, 40, 150, 250).forEach { assertEquals(ground, image.getColor(200, it), "at $it") }
    }

    private fun colourIn(
        style: MapStyle,
        argb: Long,
    ) = style
        .applyTo(plainTile(argb.toInt()))
        .asSkiaBitmap()
        .getColor(100, 100)
        .let { Color(it) }

    @Test
    fun aGreyMapHasNoColourAndANightMapIsDark() {
        assertEquals(Color.Red, colourIn(MapStyle.STANDARD, 0xFFFF0000))
        val grey = colourIn(MapStyle.GREY, 0xFF80C040)
        assertTrue(grey.red == grey.green && grey.green == grey.blue && grey.red in 0.6f..0.75f, "$grey")
        // The land, a motorway, a wood, water and the letters of the standard map of OpenStreetMap
        val land = colourIn(MapStyle.NIGHT, 0xFFF2EFE9)
        assertTrue(land.luminance() < 0.03f, "$land")
        for ((channel, ground) in listOf(
            land.red to MapStyle.NIGHT.ground.red,
            land.blue to MapStyle.NIGHT.ground.blue,
        )) {
            assertEquals(ground, channel, 0.01f, "the ground is that of the land")
        }
        assertTrue(colourIn(MapStyle.NIGHT, 0xFFFFFFFF).luminance() < land.luminance())
        assertTrue(colourIn(MapStyle.NIGHT, 0xFF000000).luminance() > 0.5f, "letters are light")
        colourIn(MapStyle.NIGHT, 0xFFAAD3DF).run { assertTrue(blue > red, "water stays blue") }
        colourIn(MapStyle.NIGHT, 0xFFADD19E).run { assertTrue(green > red && green > blue, "a wood stays green") }
        assertEquals(1f, land.alpha)
    }

    /** A click with the mouse, or a drag when it ends elsewhere. */
    private fun ImageComposeScene.touch(
        from: Offset,
        to: Offset = from,
    ) {
        sendPointerEvent(PointerEventType.Press, from, button = PointerButton.Primary)
        for (i in 1..4) if (from != to) sendPointerEvent(PointerEventType.Move, from + (to - from) * (i / 4f))
        sendPointerEvent(PointerEventType.Release, to, button = PointerButton.Primary)
    }

    /** TC-MA-04, REQ-F-061. */
    @Test
    fun theMapNamesItsSourceInEveryStyle() {
        val source = TileSource.OPEN_STREET_MAP.attribution
        for (style in MapStyle.entries) {
            val state = MapState(scene, camera)
            val opened = mutableListOf<String>()
            val window =
                ImageComposeScene(view.width, view.height, Density(1f)) {
                    MapView(state, NoTiles(style, source), Modifier.fillMaxSize(), opened::add)
                }
            val image = window.render()
            save("credit-${style.name.lowercase()}", image)
            val pixels = Bitmap.makeFromImage(image)
            val strip = pixels.getColor(5, view.height - 3)
            assertNotEquals(style.ground.toArgb(), strip, "a strip along the whole edge")
            val letters = (view.width - 170..<view.width).count { x -> pixels.getColor(x, view.height - 8) != strip }
            assertTrue(letters > 20, "$style: $letters")
            // On the left there is map
            window.touch(Offset(20f, view.height - 8f))
            assertEquals(emptyList(), opened)
            window.touch(Offset(view.width - 60f, view.height - 40f))
            assertEquals(listOf("https://www.openstreetmap.org/copyright"), opened)
            // A drag that starts on the name moves the map
            window.touch(Offset(view.width - 60f, view.height - 8f), Offset(view.width - 160f, view.height - 80f))
            assertTrue(state.camera.x > camera.x)
            assertEquals(1, opened.size)
            window.close()
        }
    }

    @Test
    fun aSourceWithoutAPageCannotBeTapped() {
        val opened = mutableListOf<String>()
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) {
                val tiles = NoTiles(MapStyle.STANDARD, Attribution("My own server"))
                MapView(remember { MapState(scene, camera) }, tiles, Modifier.fillMaxSize(), opened::add)
            }
        window.render()
        window.touch(Offset(view.width - 40f, view.height - 8f))
        assertEquals(emptyList(), opened)
        window.close()
    }

    /** TC-MA-16: the outlines are those for the map that lies below. */
    @Test
    fun atNightfallThePointsAreDrawnAgain() {
        point(200, 150, LevelClass.BLUE)
        val state = MapState(scene, camera)
        var style by mutableStateOf(MapStyle.STANDARD)
        val window =
            ImageComposeScene(view.width, view.height, Density(1f)) {
                MapView(state, NoTiles(style), Modifier.fillMaxSize())
            }
        var time = 0L

        fun frame() = window.render(time).also { time += 16_000_000L }
        waitFor { frame().let { state.sharp != null } }
        val day = state.sharp
        style = MapStyle.NIGHT
        frame()
        assertTrue(state.shown().isNotEmpty(), "the old picture stays until then")
        waitFor { frame().let { state.sharp != day } }
        assertEquals(MapColours.NIGHT, state.sharp?.looks?.colours)
        assertEquals(1, state.shown().size)
        // Also while it moves
        waitFor { state.moveOn().also { frame() }.covered == 1.0 && state.shown().size == 2 }
        style = MapStyle.STANDARD
        frame()
        waitFor { state.keepMoving().also { frame() }.covered == 1.0 }
        assertEquals(setOf(MapColours.DAY), state.shown().map { it.looks.colours }.toSet())
        window.close()
    }
}
