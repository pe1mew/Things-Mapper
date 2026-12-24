// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.LevelClass
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.BeforeTest

/** Draws maps in memory; the pictures are in `build/map-images`. */
abstract class MapImageTest {
    protected val view = Viewport(400, 300)
    protected val camera = Camera.at(52.0, 5.0, 13.0, view)
    protected val scene = MapScene()

    /** Compose draws into pictures only after a window of it has been made. */
    @BeforeTest
    fun prepareCompose() = ImageComposeScene(1, 1).close()

    protected fun lat(py: Int) = WebMercator.lat(camera.worldY(0.0, py.toDouble()))

    protected fun lon(px: Int) = WebMercator.lon(camera.worldX(px.toDouble(), 0.0))

    protected fun point(
        px: Int,
        py: Int,
        level: LevelClass,
        look: PointLook = PointLook.LIVE,
        provisional: Boolean = false,
    ) = scene.addPoint(lat(py), lon(px), level, look, provisional)

    /** On one thread, as in an application: a picture that comes from another one may miss the next frame. */
    protected fun draw(
        name: String,
        style: MapStyle = MapStyle.STANDARD,
        state: MapState = MapState(scene, camera),
        tiles: TileImages = NoTiles(style),
        change: () -> Unit = {},
    ): Bitmap =
        runBlocking {
            val here = coroutineContext.minusKey(Job)
            val window =
                state.camera.viewport.run {
                    ImageComposeScene(width, height, Density(density), here) {
                        MapView(state, tiles, Modifier.fillMaxSize())
                    }
                }

            suspend fun settled(): Image {
                repeat(2000) {
                    val isThere = state.sharp?.scene?.version == scene.version && !state.misses()
                    // The sharp picture came after the latest frame, so that one does not show it yet
                    val image = window.render(it * 16_000_000L)
                    if (isThere && scene.slides.isEmpty && it > 2) return image
                    delay(5)
                }
                error("the picture of lines and points did not come")
            }
            settled()
            change()
            state.changed()
            val image = settled()
            window.close()
            save(name, image)
            Bitmap.makeFromImage(image)
        }

    protected fun save(
        name: String,
        image: Image,
    ) = File("build/map-images")
        .apply { mkdirs() }
        .resolve("$name.png")
        .writeBytes(checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes)

    internal class NoTiles(
        override val style: MapStyle,
        override val attribution: Attribution? = null,
    ) : TileImages {
        override fun image(id: TileId): ImageBitmap? = null
    }

    protected fun Bitmap.rgb(
        x: Int,
        y: Int,
    ) = getColor(x, y) and 0xFFFFFF

    /** How much of a pixel is red on the empty map, which has green of its own. */
    protected fun Bitmap.shareOfRed(
        x: Int,
        y: Int,
    ) = 1 - ((getColor(x, y) shr 8) and 0xFF) / ((ground shr 8) and 0xFF).toDouble()

    protected val ground = MapStyle.STANDARD.ground.toArgb()

    /** A click with the mouse, or a drag when it ends elsewhere. */
    protected fun ImageComposeScene.touch(
        from: Offset,
        to: Offset = from,
    ) {
        sendPointerEvent(PointerEventType.Press, from, button = PointerButton.Primary)
        for (i in 1..4) if (from != to) sendPointerEvent(PointerEventType.Move, from + (to - from) * (i / 4f))
        sendPointerEvent(PointerEventType.Release, to, button = PointerButton.Primary)
    }
}
