// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Part of the width and height that the sharp picture has beyond each edge, so that a short drag needs no other. */
private const val MARGIN = 0.2

/** Pixels of a draft; a map of more than half of them gets at least [LEAST_DRAFT] times its width and height. */
private const val DRAFT_PIXELS = 1_600_000.0
private const val LEAST_DRAFT = 1.5
private const val MOST_DRAFT = 3.0

/** So many points, lines or corners of the track may be missing from a picture; every frame draws them. */
internal const val MOST_MISSING = 30

/** A picture is shown at another zoom up to this difference. */
private const val ZOOM_REACH = 0.5
private const val SAME_ZOOM = 1e-9

/** What a picture shows, and in which colours. */
internal data class Looks(
    val layers: MapLayers = MapLayers(),
    val colours: MapColours = MapColours.DAY,
)

/** Track, lines, gateways and points as one picture, with what it was drawn for. */
internal class Overlay(
    val image: ImageBitmap,
    val camera: Camera,
    val scene: SceneSnapshot,
    val markers: Markers,
    val looks: Looks,
) {
    fun has(point: Int) = point < scene.data.points.count && !scene.isProvisional(point)

    /** Whether little enough is missing from it to be drawn on top; other changes to the gateways always are. */
    fun isFresh(
        now: SceneSnapshot,
        looks: Looks,
    ) = this.looks == looks && scene.corrections == now.corrections &&
        now.data.points.count - scene.data.points.count <= MOST_MISSING &&
        now.data.lines.count - scene.data.lines.count <= MOST_MISSING &&
        now.data.track.count - scene.data.track.count <= MOST_MISSING

    /** Whether it is as good as a new one for this camera. */
    fun isExact(now: Camera) = suits(now, looks) && isAtZoomOf(now) && share(now) == 1.0

    fun isAtZoomOf(now: Camera) = abs(camera.zoom - now.zoom) < SAME_ZOOM

    /** Whether it shows the right things at about the right size, though perhaps not everywhere. */
    fun suits(
        now: Camera,
        looks: Looks,
    ) = this.looks == looks && camera.rotationDeg == now.rotationDeg && abs(camera.zoom - now.zoom) <= ZOOM_REACH

    /** Whether half of what a sharp picture has beyond the edges is still there. */
    fun hasMargin(now: Camera): Boolean {
        val room = 1 + MARGIN
        return share(now, (now.viewport.width * room).toInt(), (now.viewport.height * room).toInt()) == 1.0
    }

    /** The share of the map [now] that it covers. */
    fun share(now: Camera): Double = share(now, now.viewport.width, now.viewport.height)

    /** Whether there is still room for a drag: half of what a new draft has beyond the edges. */
    fun hasRoom(now: Camera): Boolean {
        val room = (1 + now.draftFactor()) / 2
        return share(now, (now.viewport.width * room).toInt(), (now.viewport.height * room).toInt()) == 1.0
    }

    /** The share of an area of this size around the centre of the map. */
    private fun share(
        now: Camera,
        width: Int,
        height: Int,
    ): Double {
        val scale = now.scale / camera.scale
        val x = now.screenX(camera.x, camera.y) - now.viewport.width / 2.0
        val y = now.screenY(camera.x, camera.y) - now.viewport.height / 2.0
        return overlap(x, camera.viewport.width * scale, width) * overlap(y, camera.viewport.height * scale, height)
    }

    private fun overlap(
        centre: Double,
        size: Double,
        area: Int,
    ) = ((min(centre + size / 2, area / 2.0) - max(centre - size / 2, -area / 2.0)) / area).coerceIn(0.0, 1.0)
}

/** The camera of the sharp picture: a little more than the map. */
internal fun Camera.forSharp(): Camera = copy(viewport = viewport.grown(1 + 2 * MARGIN, viewport.density))

/** The camera of a draft: much more than the map, with at most one pixel per dp. */
internal fun Camera.forDraft(): Camera = copy(viewport = viewport.grown(draftFactor(), min(1f, viewport.density)))

private fun Camera.draftFactor(): Double {
    val shrink = min(1f, viewport.density) / viewport.density
    val pixels = max(1.0, viewport.width * viewport.height * shrink.toDouble() * shrink)
    return sqrt(DRAFT_PIXELS / pixels).coerceIn(LEAST_DRAFT, MOST_DRAFT)
}

private fun Viewport.grown(
    factor: Double,
    density: Float,
): Viewport {
    val scale = factor * density / this.density
    return Viewport((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1), density)
}
