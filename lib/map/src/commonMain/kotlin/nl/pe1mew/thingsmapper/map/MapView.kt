// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import nl.pe1mew.thingsmapper.core.Fix
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.TimeSource
import kotlin.time.measureTimedValue

private const val SAME_SCALE = 1e-6

/** A tile covers four of the next zoom level. */
private const val QUARTERS = 4

/** The map rests when it has not moved for so long. */
private const val REST_MS = 100L

/** The sharp picture is kept so many times as long as it took to draw: a tenth of the time of one processor core. */
private const val PAUSE = 10

/** How much of the map something else covers along its edges, in pixels, such as a sheet (04 GUI design, SCR-02). */
public data class Margins(
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
) {
    /** From the centre of the map to the centre of the part that can be seen. */
    internal val aside: Offset get() = Offset((left - right) / 2f, (top - bottom) / 2f)
}

/**
 * What the map shows; the screen around it changes the scene and calls [changed]. When the camera [isNew], and not
 * the one of an earlier use, the first position brings the map to street level.
 */
public class MapState(
    public val scene: MapScene,
    camera: Camera,
    isNew: Boolean = false,
) {
    public var camera: Camera by mutableStateOf(camera)
    public var layers: MapLayers by mutableStateOf(MapLayers())

    /** They go with the style of the tiles. */
    internal var colours by mutableStateOf(MapColours.DAY)
    internal val looks get() = Looks(layers, colours)

    internal var version by mutableIntStateOf(scene.version)

    /** How far the track is, as the frames show it. */
    internal var steps by mutableIntStateOf(scene.steps)

    /** The sharp picture of lines, gateways and points, drawn when the map rests. */
    internal var sharp by mutableStateOf<Overlay?>(null)

    /** What stands in for it where it does not reach, or does not suit any more. */
    internal var draft by mutableStateOf<Overlay?>(null)

    /** Whether the map has stood still for a moment. */
    internal var rests by mutableStateOf(true)

    /** How often lines, gateways and points were drawn in the background; for measuring. */
    public var drawings: Int = 0
        internal set

    /** The share of the map, 0…1, on which lines, gateways and points are drawn; for measuring. */
    public val covered: Double get() = shown().maxOfOrNull { it.share(camera) } ?: 0.0

    /** Whether nothing moves and nothing is being drawn in the background; for measuring. */
    public val isFinished: Boolean get() = rests && !misses() && scene.slides.isEmpty

    public val following: Following = Following(this, isNew)

    private var fix by mutableStateOf<Fix?>(null)

    /** The own position; null in a session that does not use it, and as long as there is none. */
    public var position: Fix?
        get() = fix
        set(value) {
            fix = value
            following.step()
        }

    /** What the map follows stays in the middle of the part that is left. */
    public var margins: Margins = Margins()
        set(value) {
            if (value == field) return
            field = value
            following.step()
        }

    /** Whether nobody has moved the map yet, and nothing was there to follow; then it is not worth keeping. */
    public val isNew: Boolean get() = following.isNew

    /** Whether the map shows no more than about where the user is, until there is something better (FDS-4.1). */
    public val isApproximate: Boolean get() = following.isWide

    /** The same view of another [scene], for the next session. */
    public fun next(scene: MapScene): MapState =
        MapState(scene, camera, isNew).also {
            it.layers = layers
            it.colours = colours
            it.margins = margins
            it.following.like(following)
            it.position = position
        }

    /** To the next whole zoom level, as the buttons do. */
    public fun zoom(
        scope: CoroutineScope,
        levels: Int,
    ): Unit = motion.zoom(scope, levels)

    internal fun resize(to: Viewport) {
        camera = camera.copy(viewport = to)
        // The circle of an approximate position may need more room now, or less
        if (isApproximate) following.step()
    }

    /** Shows the changes to the scene. */
    public fun changed() {
        version = scene.version
        steps = scene.steps
        if (following.mode != FollowMode.POSITION) following.step()
    }

    /** The pictures for this frame, the upper one first. */
    internal fun shown(): List<Overlay> {
        // A draft at the zoom of the map is moved; a sharp picture of about that zoom would be scaled in every frame
        val exact = draft?.takeIf { it.looks == looks && it.isExact(camera) }
        val upper = sharp?.takeIf { it.suits(camera, looks) && (exact == null || it.isAtZoomOf(camera)) }
        val whole = upper != null && upper.share(camera) == 1.0
        val lower = draft?.takeIf { !whole && it.looks == looks }
        // After a bend no picture suits, and a map that follows may have left its draft far behind
        val old = sharp?.takeIf { upper == null && (lower == null || lower.share(camera) < it.share(camera)) }
        return old?.let { listOf(it) } ?: listOfNotNull(upper, lower)
    }

    /** While the map [zooms], a draft of about its zoom will do; after that, scaling it would slow down every frame. */
    internal fun needsDraft(zooms: Boolean): Boolean {
        // A map that follows gets its next sharp picture before it needs anything else
        val rests =
            sharp?.let {
                it.looks == looks && it.share(camera) == 1.0 &&
                    (it.camera.showsLike(camera) || (following.isBusy && it.isExact(camera)))
            } ?: false
        val fits =
            draft?.let {
                isFresh(it) && it.suits(camera, looks) && it.hasRoom(camera) && (zooms || it.isAtZoomOf(camera))
            } ?: false
        return !rests && !fits
    }

    internal val pinch = Pinch()
    internal val motion = Motion(this)

    /** Counts the frames in which points were on their way to their final place. */
    internal var slideFrames by mutableIntStateOf(0)
    internal var slideScale = 1f

    /** What was drawn on top of the pictures in the latest frame. */
    internal var news: News? = null

    /** When the sharp picture may be drawn again for something that is drawn on top until then. */
    internal var nextSharp = TimeSource.Monotonic.markNow()

    /** Whether the sharp picture is not the very latest. */
    internal fun misses(): Boolean = sharp?.scene?.version != version || needsSharp()

    /** Whether the sharp picture cannot be used, not even with something drawn on top. */
    internal fun needsSharp(): Boolean {
        val old = sharp ?: return true
        // A map that follows moves on, so the next picture has to be ready before this one ends
        val isSoonLeft = following.isBusy && !old.hasMargin(camera)
        return isSoonLeft || !isFresh(old) || !old.isExact(camera) ||
            old.scene.data.gateways.count != scene.gatewayCount
    }

    private var markers: Markers? = null

    /** The symbols of the gateways at the zoom of the map. */
    internal fun markers(): Markers {
        val gateways = scene.current().data.gateways
        return markers?.takeIf { it.isFor(gateways, camera.zoom) }
            ?: Markers(gateways, camera.zoom).also { markers = it }
    }

    /** Reads the version, so that a flow of it notices a change to the scene. */
    internal fun isFresh(picture: Overlay): Boolean =
        version >= 0 && steps >= 0 && picture.isFresh(scene.current(), looks)
}

/**
 * The map (TDS-7.3). A frame draws the tiles and moves a finished picture of lines, gateways and points over
 * them; that picture is drawn in the background. What is newer than it is drawn on top.
 *
 * The map names the source of its tiles. A tap on that calls [openPage] with the address of a page; without it the
 * browser of the system opens the page. A tap on a gateway calls [onGateway] with its number in the scene, and one on
 * a group of them zooms in on it. A double tap elsewhere zooms in there.
 */
@Composable
public fun MapView(
    state: MapState,
    tiles: TileImages,
    modifier: Modifier = Modifier,
    openPage: ((String) -> Unit)? = null,
    onGateway: (Int) -> Unit = {},
) {
    val colours = tiles.style.colours
    val density = LocalDensity.current.density
    val symbols = symbols(colours, density)
    val small = symbols(colours, min(1f, density))

    SideEffect { state.colours = colours }
    WhileShown(state, small) {
        var zoom = Double.NaN
        snapshotFlow { state.camera to state.looks }.conflate().collect { (camera, _) ->
            val zooms = camera.zoom != zoom
            zoom = camera.zoom
            if (state.needsDraft(zooms)) {
                val old = state.draft
                state.draft = state.paint(small, draft = true)
                releaseLater(old)
            }
        }
    }
    WhileShown(state, symbols) {
        // A map that moves again needs another picture; new points do not, or many of them would never let one finish
        snapshotFlow { state.following.rest }.collectLatest {
            state.rests = false
            if (state.sharp != null) delay(REST_MS)
            state.rests = true
            while (true) {
                snapshotFlow { state.misses() }.first { it }
                // What is missing is drawn on top meanwhile, unless it is too much
                withTimeoutOrNull(-state.nextSharp.elapsedNow()) { snapshotFlow { state.needsSharp() }.first { it } }
                val old = state.sharp
                val (new, duration) = measureTimedValue { state.paint(symbols, draft = false) }
                state.sharp = new
                state.nextSharp = TimeSource.Monotonic.markNow() + duration * PAUSE
                releaseLater(old)
            }
        }
    }

    LoadTiles(state, tiles)
    WhileShown(state) { state.slidePoints() }
    val scope = rememberCoroutineScope()

    Box(
        modifier
            .onSizeChanged { state.resize(Viewport(it.width, it.height, density)) }
            .onGloballyPositioned {
                state.pinch.origin = it.positionOnScreen()
                state.pinch.end = state.pinch.origin + Offset(it.size.width.toFloat(), it.size.height.toFloat())
            }.mapGestures(state, scope)
            .mapTaps(state, scope, onGateway),
    ) {
        Canvas(Modifier.matchParentSize()) {
            clipRect {
                // While the map moves, speed counts more than smooth edges
                drawTiles(state.camera, tiles, if (state.rests) FilterQuality.Low else FilterQuality.None)
                drawTrackEnd(state, symbols)
                drawPictures(state.shown(), state.camera)
                drawNewer(state, symbols)
                state.position?.let { drawPosition(it, state.camera, colours) }
            }
        }
        tiles.attribution?.let { Credit(it, colours, Modifier.align(Alignment.BottomCenter), openPage) }
    }
}

@Composable
private fun symbols(
    colours: MapColours,
    density: Float,
): Symbols {
    val fonts = LocalFontFamilyResolver.current
    val languages = LocalLocaleList.current
    val fontScale = LocalDensity.current.fontScale
    return remember(colours, density, fonts, languages, fontScale) {
        Symbols(colours, density, Texts(fonts, languages, Density(density, fontScale), colours))
    }
}

@Composable
private fun LoadTiles(
    state: MapState,
    tiles: TileImages,
) = WhileShown(state, tiles) {
    tiles.load(snapshotFlow { state.camera.wantedTiles(tiles) })
}

/** A frame on its way to the screen may still need the picture. */
private fun CoroutineScope.releaseLater(picture: Overlay?) {
    if (picture == null) return
    launch {
        repeat(2) { withFrameNanos { } }
        picture.image.release()
    }
}

private suspend fun MapState.paint(
    symbols: Symbols,
    draft: Boolean,
): Overlay {
    val scene = scene.snapshot()
    val (camera, layers) = camera to layers
    val markers = markers()
    val captions = captions(symbols, if (draft) camera.forDraft() else camera.forSharp())
    val picture =
        withContext(Dispatchers.Default) {
            OverlayPainter(symbols, layers, draft, captions) { ensureActive() }.paint(scene, camera, markers)
        }
    drawings++
    return picture
}

private fun DrawScope.drawTiles(
    camera: Camera,
    tiles: TileImages,
    quality: FilterQuality,
) {
    val visible = camera.visibleTiles(tiles)
    if (!camera.isInsideWorld() || visible.isEmpty() || visible.any { tiles.image(it.id) == null }) {
        drawRect(tiles.style.ground)
    }
    val z = visible.firstOrNull()?.id?.z ?: return
    val side = camera.scale / (1 shl z)
    // Turned edges are smoothed, and the ground would shine through where two of them meet
    val overlap = if (camera.rotationDeg == 0.0) 0 else 1
    withTransform({ rotate(camera.rotationDeg.toFloat()) }) {
        visible.forEach { tile ->
            // The edges of neighbours are rounded alike, so no gap shows between them
            val left = floor(size.width / 2 + tile.column * side - camera.x * camera.scale).toInt()
            val top = floor(size.height / 2 + tile.id.y * side - camera.y * camera.scale).toInt()
            val right = floor(size.width / 2 + (tile.column + 1) * side - camera.x * camera.scale).toInt()
            val bottom = floor(size.height / 2 + (tile.id.y + 1) * side - camera.y * camera.scale).toInt()
            drawTile(tiles, tile.id, IntRect(left, top, right + overlap, bottom + overlap), quality)
        }
    }
}

/** The tile, or what there is of its place at other zoom levels. */
private fun DrawScope.drawTile(
    tiles: TileImages,
    id: TileId,
    to: IntRect,
    quality: FilterQuality,
) {
    val image = tiles.image(id)
    val part = image?.let { Part(it, 0, 0, it.width) } ?: tiles.coarser(id)
    if (part != null) {
        val side = IntSize(part.side, part.side)
        drawImage(part.image, IntOffset(part.left, part.top), side, to.topLeft, to.size, filterQuality = quality)
    }
    if (image != null || id.z >= tiles.zooms.last) return
    for (i in 0..<QUARTERS) {
        val column = i % 2
        val row = i / 2
        val quarter = tiles.image(TileId(id.z + 1, 2 * id.x + column, 2 * id.y + row)) ?: continue
        val left = to.left + column * to.width / 2
        val top = to.top + row * to.height / 2
        val right = to.left + (column + 1) * to.width / 2
        val bottom = to.top + (row + 1) * to.height / 2
        drawImage(
            quarter,
            dstOffset = IntOffset(left, top),
            dstSize = IntSize(right - left, bottom - top),
            filterQuality = quality,
        )
    }
}

/** The upper picture, and the lower one around it. */
internal fun DrawScope.drawPictures(
    pictures: List<Overlay>,
    camera: Camera,
) {
    val upper = pictures.firstOrNull() ?: return
    val lower = pictures.getOrNull(1)
    if (lower != null) {
        val size = upper.camera.viewport.run { Size(width.toFloat(), height.toFloat()) }
        val half = size * ((camera.scale / upper.camera.scale) / 2).toFloat()
        val left = floor(camera.screenX(upper.camera.x, upper.camera.y) - half.width).toFloat()
        val top = floor(camera.screenY(upper.camera.x, upper.camera.y) - half.height).toFloat()
        val right = left + 2 * half.width
        val bottom = top + 2 * half.height
        // Four strips around the upper one: without a graphics chip a clip with a hole is slow
        val strips =
            listOf(
                Rect(0f, 0f, this.size.width, top),
                Rect(0f, bottom, this.size.width, this.size.height),
                Rect(0f, max(0f, top), left, min(bottom, this.size.height)),
                Rect(right, max(0f, top), this.size.width, min(bottom, this.size.height)),
            )
        strips.filter { it.width > 0 && it.height > 0 }.forEach {
            clipRect(it.left, it.top, it.right, it.bottom) { drawOverlay(lower, camera) }
        }
    }
    drawOverlay(upper, camera)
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
        drawPicture(overlay.image, at, FilterQuality.None)
        return
    }
    // A draft on a screen with many pixels is enlarged a lot; the graphics chip smooths it at no cost
    val quality = if (from.viewport.density < camera.viewport.density) FilterQuality.Low else FilterQuality.None
    withTransform({
        translate(x, y)
        rotate(turn, Offset.Zero)
        scale(scale, scale, Offset.Zero)
    }) { drawPicture(overlay.image, corner, quality) }
}

private fun DrawScope.drawPicture(
    image: ImageBitmap,
    at: Offset,
    quality: FilterQuality,
) {
    val corner = IntOffset(at.x.roundToInt(), at.y.roundToInt())
    drawImage(
        image,
        dstOffset = corner,
        dstSize = IntSize(image.width, image.height),
        filterQuality = quality,
    )
}
