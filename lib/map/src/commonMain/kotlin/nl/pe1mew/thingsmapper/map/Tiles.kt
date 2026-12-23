// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.flow.Flow
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val HALF = 0.5

/** So many zoom levels a tile may be enlarged. */
private const val COARSER = 5

/** Address of a tile at a source. */
public data class TileId(
    val z: Int,
    val x: Int,
    val y: Int,
)

/** A tile in view; [column] counts on beyond the date line, where [id] starts again at 0. */
public data class VisibleTile(
    val id: TileId,
    val column: Int,
)

/** The pictures of the base map. */
public fun interface TileImages {
    /** Null while the tile is not there yet. Called for every frame. */
    public fun image(id: TileId): ImageBitmap?

    /** The zoom levels that there are. */
    public val zooms: IntRange get() = Camera.MIN_ZOOM.toInt()..Camera.MAX_ZOOM.toInt()

    public val style: MapStyle get() = MapStyle.STANDARD

    /** The source, which the map names. */
    public val attribution: Attribution? get() = null

    /** Brings the [wanted] tiles, the most urgent first; runs as long as a map shows them. */
    public suspend fun load(wanted: Flow<List<TileId>>) {}
}

/** More tiles than this are in view only when the map is much smaller than the lowest zoom level of the source. */
private const val MOST_IN_VIEW = 400

/** The tiles of this source that are in view. */
internal fun Camera.visibleTiles(tiles: TileImages): List<VisibleTile> =
    visibleTiles(tiles.zooms.first, tiles.zooms.last).takeIf { it.size <= MOST_IN_VIEW }.orEmpty()

/** Those tiles, from the centre of the map outwards. */
internal fun Camera.wantedTiles(tiles: TileImages): List<TileId> {
    val visible = visibleTiles(tiles)
    val n = 1 shl (visible.firstOrNull()?.id?.z ?: 0)
    return visible.sortedBy { hypot(it.column + HALF - x * n, it.id.y + HALF - y * n) }.map { it.id }.distinct()
}

/** Part of a picture, in pixels. */
internal class Part(
    val image: ImageBitmap,
    val left: Int,
    val top: Int,
    val side: Int,
)

/** The part of a coarser tile that shows the place of this one, for as long as this one is not there. */
internal fun TileImages.coarser(id: TileId): Part? {
    for (up in 1..minOf(COARSER, id.z)) {
        val whole = image(TileId(id.z - up, id.x shr up, id.y shr up))?.let { Part(it, 0, 0, it.width) }
        if (whole != null) return whole.within(id, up)
    }
    return null
}

/** Of a tile that is [up] zoom levels coarser. */
private fun Part.within(
    id: TileId,
    up: Int,
): Part? {
    val part = side shr up
    val mask = (1 shl up) - 1
    return if (part > 0) Part(image, (id.x and mask) * part, (id.y and mask) * part, part) else null
}

/** The tiles that cover the screen (TC-MA-02). On a dense screen a finer zoom of the source is taken. */
public fun Camera.visibleTiles(
    minZoom: Int = Camera.MIN_ZOOM.toInt(),
    maxZoom: Int = Camera.MAX_ZOOM.toInt(),
): List<VisibleTile> {
    val z = (zoom + log2(viewport.density)).roundToInt().coerceIn(minZoom, maxZoom)
    val n = 1 shl z
    val w = viewport.width.toDouble()
    val h = viewport.height.toDouble()
    val xs = listOf(worldX(0.0, 0.0), worldX(w, 0.0), worldX(0.0, h), worldX(w, h))
    val ys = listOf(worldY(0.0, 0.0), worldY(w, 0.0), worldY(0.0, h), worldY(w, h))
    val columns = floor(xs.min() * n).toInt()..floor(xs.max() * n).toInt()
    val rows = max(0, floor(ys.min() * n).toInt())..min(n - 1, floor(ys.max() * n).toInt())
    return rows.flatMap { y -> columns.map { x -> VisibleTile(TileId(z, x.mod(n), y), x) } }
}

/** Whether the map shows nothing beyond the poles, where there are no tiles. */
internal fun Camera.isInsideWorld(): Boolean {
    val reach = hypot(viewport.width.toDouble(), viewport.height.toDouble()) / 2 / scale
    return y - reach >= 0 && y + reach <= 1
}
