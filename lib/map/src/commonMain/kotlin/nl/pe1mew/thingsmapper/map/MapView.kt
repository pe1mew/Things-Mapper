// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log2
import kotlin.math.roundToInt

private const val ZOOM_PER_WHEEL_STEP = 0.5
private const val SAME_SCALE = 1e-6

/** What the map shows; the screen around it changes the scene and calls [changed]. */
public class MapState(
    public val scene: MapScene,
    camera: Camera,
) {
    public var camera: Camera by mutableStateOf(camera)
    public var layers: MapLayers by mutableStateOf(MapLayers())

    internal var version by mutableIntStateOf(scene.version)

    internal var overlay by mutableStateOf<Overlay?>(null)

    /** Shows the changes to the scene. */
    public fun changed() {
        version = scene.version
    }
}

/**
 * The map (TDS-7.3). A frame draws the tiles and moves one finished picture of lines, gateways and points over
 * them; that picture is drawn anew in the background after a change. What is newer than it is drawn on top.
 */
@Composable
public fun MapView(
    state: MapState,
    tiles: TileImages,
    modifier: Modifier = Modifier,
    colours: MapColours = MapColours.DAY,
) {
    val density = LocalDensity.current.density
    val symbols = remember(colours, density) { Symbols(colours, density) }

    LaunchedEffect(state, symbols) {
        snapshotFlow { Triple(state.camera, state.version, state.layers) }.conflate().collect { (camera, _, layers) ->
            val scene = state.scene.snapshot()
            state.overlay = withContext(Dispatchers.Default) { OverlayPainter(symbols, layers).paint(scene, camera) }
        }
    }

    Canvas(
        modifier
            .onSizeChanged { state.camera = state.camera.copy(viewport = Viewport(it.width, it.height, density)) }
            .pointerInput(state) {
                detectTransformGestures { centre, pan, zoom, _ ->
                    val at = state.camera.panned(pan.x.toDouble(), pan.y.toDouble())
                    state.camera = at.zoomed(at.zoom + log2(zoom), centre.x.toDouble(), centre.y.toDouble())
                }
            }.pointerInput(state) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type != PointerEventType.Scroll) continue
                        val change = event.changes.first()
                        val zoom = state.camera.zoom - change.scrollDelta.y * ZOOM_PER_WHEEL_STEP
                        val at = change.position
                        state.camera = state.camera.zoomed(zoom, at.x.toDouble(), at.y.toDouble())
                    }
                }
            },
    ) {
        // While the finished picture lags behind the camera, speed counts more than smooth edges
        val moving = state.overlay?.camera?.showsLike(state.camera) != true
        drawTiles(state.camera, tiles, if (moving) FilterQuality.None else FilterQuality.Low)
        state.overlay?.let { drawOverlay(it, state.camera) }
        drawNewer(state, symbols)
    }
}

private fun DrawScope.drawTiles(
    camera: Camera,
    tiles: TileImages,
    quality: FilterQuality,
) {
    val visible = camera.visibleTiles()
    val z = visible.firstOrNull()?.id?.z ?: return
    val side = camera.scale / (1 shl z)
    withTransform({ rotate(camera.rotationDeg.toFloat()) }) {
        visible.forEach { tile ->
            val image = tiles.image(tile.id) ?: return@forEach
            // The edges of neighbours are rounded alike, so no gap shows between them
            val left = floor(size.width / 2 + tile.column * side - camera.x * camera.scale).toInt()
            val top = floor(size.height / 2 + tile.id.y * side - camera.y * camera.scale).toInt()
            val right = floor(size.width / 2 + (tile.column + 1) * side - camera.x * camera.scale).toInt()
            val bottom = floor(size.height / 2 + (tile.id.y + 1) * side - camera.y * camera.scale).toInt()
            drawImage(
                image,
                dstOffset = IntOffset(left, top),
                dstSize = IntSize(right - left, bottom - top),
                filterQuality = quality,
            )
        }
    }
}

/** Puts the finished picture where its content is now, also when the camera has moved, zoomed or turned since. */
private fun DrawScope.drawOverlay(
    overlay: Overlay,
    camera: Camera,
) {
    val from = overlay.camera
    val x = camera.screenX(from.x, from.y).toFloat()
    val y = camera.screenY(from.x, from.y).toFloat()
    val scale = (camera.scale / from.scale).toFloat()
    val turn = (camera.rotationDeg - from.rotationDeg).toFloat()
    val corner = Offset(-from.viewport.width / 2f, -from.viewport.height / 2f)
    if (abs(scale - 1) < SAME_SCALE && turn == 0f) {
        val at = Offset(floor(x + corner.x), floor(y + corner.y))
        drawPicture(overlay.image, at)
        return
    }
    withTransform({
        translate(x, y)
        rotate(turn, Offset.Zero)
        scale(scale, scale, Offset.Zero)
    }) { drawPicture(overlay.image, corner) }
}

private fun DrawScope.drawPicture(
    image: ImageBitmap,
    at: Offset,
) {
    val corner = IntOffset(at.x.roundToInt(), at.y.roundToInt())
    drawImage(
        image,
        dstOffset = corner,
        dstSize = IntSize(image.width, image.height),
        filterQuality = FilterQuality.None,
    )
}
