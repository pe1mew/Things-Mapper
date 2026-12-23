// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin

/** Side of a tile in dp. */
public const val TILE_SIZE: Int = 256

private const val HALF_CIRCLE = 180.0

/** The size of the map in pixels and the number of pixels per dp. */
public data class Viewport(
    val width: Int,
    val height: Int,
    val density: Float = 1f,
)

/** What the map shows (TDS-7.1): the place in its centre, in world coordinates, zoom and rotation. */
public data class Camera(
    val x: Double,
    val y: Double,
    val zoom: Double,
    val viewport: Viewport,
    val rotationDeg: Double = 0.0,
) {
    /** Pixels for the width of the whole world. */
    val scale: Double = TILE_SIZE * viewport.density * 2.0.pow(zoom)

    private val cos = cos(rotationDeg * PI / HALF_CIRCLE)
    private val sin = sin(rotationDeg * PI / HALF_CIRCLE)

    /** Position on the screen of a place in world coordinates, by the shorter way around the world. */
    public fun screenX(
        x: Double,
        y: Double,
    ): Double = viewport.width / 2.0 + (nearest(x - this.x) * cos - (y - this.y) * sin) * scale

    public fun screenY(
        x: Double,
        y: Double,
    ): Double = viewport.height / 2.0 + (nearest(x - this.x) * sin + (y - this.y) * cos) * scale

    /** The place at a position on the screen; x is outside 0…1 beyond the date line. */
    public fun worldX(
        px: Double,
        py: Double,
    ): Double = x + ((px - viewport.width / 2.0) * cos + (py - viewport.height / 2.0) * sin) / scale

    public fun worldY(
        px: Double,
        py: Double,
    ): Double = y + ((py - viewport.height / 2.0) * cos - (px - viewport.width / 2.0) * sin) / scale

    /** The map after a drag by this many pixels. */
    public fun panned(
        dx: Double,
        dy: Double,
    ): Camera {
        val px = viewport.width / 2.0 - dx
        val py = viewport.height / 2.0 - dy
        return copy(x = wrap(worldX(px, py)), y = worldY(px, py).coerceIn(0.0, 1.0))
    }

    /** The map at another zoom, with the place under the position on the screen staying where it is. */
    public fun zoomed(
        to: Double,
        px: Double = viewport.width / 2.0,
        py: Double = viewport.height / 2.0,
    ): Camera {
        val next = copy(zoom = to.coerceIn(MIN_ZOOM, MAX_ZOOM))
        val moved = copy(x = x + worldX(px, py) - next.worldX(px, py), y = y + worldY(px, py) - next.worldY(px, py))
        return next.copy(x = wrap(moved.x), y = moved.y.coerceIn(0.0, 1.0))
    }

    /** The same place, zoom and rotation, whatever the size of the picture. */
    internal fun showsLike(other: Camera): Boolean =
        x == other.x && y == other.y && zoom == other.zoom && rotationDeg == other.rotationDeg

    private fun nearest(dx: Double) = dx - round(dx)

    private fun wrap(x: Double) = x.mod(1.0)

    public companion object {
        public const val MIN_ZOOM: Double = 2.0
        public const val MAX_ZOOM: Double = 19.0

        public fun at(
            lat: Double,
            lon: Double,
            zoom: Double,
            viewport: Viewport,
        ): Camera = Camera(WebMercator.x(lon), WebMercator.y(lat), zoom, viewport)
    }
}
