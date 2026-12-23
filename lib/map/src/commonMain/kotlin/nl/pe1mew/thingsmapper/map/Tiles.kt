// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.floor
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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

/** The pictures of the base map; null while a tile is not there yet. Called for every frame. */
public fun interface TileImages {
    public fun image(id: TileId): ImageBitmap?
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
