// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb

/** Half a symbol with some room, in dp. */
private const val HALF = 9f
private const val HAIRLINE = 0.8f

// From the middle of the symbol to the lower left corner of the count, in dp (design/gui/map-symbols.svg)
private const val COUNT_LEFT = 4f
private const val COUNT_BOTTOM = -3f

/** So far from its middle a group reaches with its count, in dp. */
internal const val GROUP_REACH = 40f

/** The number of a picture fits into a byte. */
private const val PICTURES_AT_ONCE = 100

/** Texts as pictures. */
internal class Captions(
    /** By the number of the gateway. */
    val labels: Map<Int, ImageBitmap> = emptyMap(),
    val counts: Map<Count, ImageBitmap> = emptyMap(),
) {
    /** How many gateways a group has, and whether one of them received the latest uplink. */
    data class Count(
        val gateways: Int,
        val isLatest: Boolean,
    )
}

/** Draws the symbols of the gateways with their hairlines and counts, and the labels that fit (FDS-8.1). */
internal class MarkerPainter(
    private val symbols: Symbols,
    private val captions: Captions,
) {
    private class Picture(
        val image: ImageBitmap,
        val centre: Offset,
    ) {
        val area =
            Rect(
                centre - Offset(image.width / 2f, image.height / 2f),
                Size(image.width.toFloat(), image.height.toFloat()),
            )
    }

    fun draw(
        gateways: Gateways,
        markers: List<Marker>,
        camera: Camera,
        target: DrawTarget,
    ) {
        val visible = markers.visible(camera)
        drawHairlines(gateways, visible.filter { it.isSpread }, camera, target)
        target.draw(labels(gateways, visible, camera))
        drawSymbols(gateways, visible, camera, target)
    }

    fun drawSymbols(
        gateways: Gateways,
        markers: List<Marker>,
        camera: Camera,
        target: DrawTarget,
    ) {
        val visible = markers.visible(camera)
        val pictures =
            visible.map {
                val level = it.level(gateways).toInt()
                Picture(symbols.gateways.getOrElse(level) { symbols.gateways.last() }, it.on(camera))
            }
        target.draw(pictures)
        target.draw(visible.mapNotNull { it.count(gateways, camera) })
    }

    private fun List<Marker>.visible(camera: Camera): List<Marker> {
        val view = camera.viewport
        val area = Rect(0f, 0f, view.width.toFloat(), view.height.toFloat()).inflate(GROUP_REACH * view.density)
        return filter { area.contains(it.on(camera)) }
    }

    private fun drawHairlines(
        gateways: Gateways,
        markers: List<Marker>,
        camera: Camera,
        target: DrawTarget,
    ) {
        val segments =
            markers.flatMap {
                val gateway = it.gateways.first()
                val x = gateways.x[gateway]
                val y = gateways.y[gateway]
                val to = it.on(camera)
                listOf(camera.screenX(x, y).toFloat(), camera.screenY(x, y).toFloat(), to.x, to.y)
            }
        val width = HAIRLINE * camera.viewport.density
        target.drawLines(segments.toFloatArray(), markers.size, symbols.colours.outline.toArgb(), width)
    }

    /** The number of gateways, at the upper right corner, where a point on the symbol does not hide it. */
    private fun Marker.count(
        gateways: Gateways,
        camera: Camera,
    ): Picture? {
        val image = captions.counts[Captions.Count(this.gateways.size, level(gateways) != EARLIER)] ?: return null
        val corner = Offset(COUNT_LEFT, COUNT_BOTTOM) * camera.viewport.density
        return Picture(image, on(camera) + corner + Offset(image.width / 2f, -image.height / 2f))
    }

    /** Beside the symbols, where they cover no symbol and no other label. */
    private fun labels(
        gateways: Gateways,
        markers: List<Marker>,
        camera: Camera,
    ): List<Picture> {
        if (captions.labels.isEmpty()) return emptyList()
        val half = HALF * camera.viewport.density
        val taken = markers.mapTo(mutableListOf()) { Rect(it.on(camera), half) }
        markers.mapNotNullTo(taken) { it.count(gateways, camera)?.area }
        return markers.mapNotNull { marker ->
            val image = captions.labels[marker.gateways.first()]?.takeIf { !marker.isGroup }
            val sides = image?.let { sides(half + it.width / 2f, half + it.height / 2f) }.orEmpty()
            sides
                .map { Picture(checkNotNull(image), marker.on(camera) + it) }
                .firstOrNull { label -> taken.none { it.overlaps(label.area) } }
                ?.also { taken += it.area }
        }
    }

    /** Where a label may be, the best place first. */
    private fun sides(
        dx: Float,
        dy: Float,
    ) = listOf(Offset(dx, 0f), Offset(-dx, 0f), Offset(0f, -dy), Offset(0f, dy))

    private fun DrawTarget.draw(pictures: List<Picture>) =
        pictures.chunked(PICTURES_AT_ONCE).forEach { some ->
            val images = some.map { it.image }.distinct()
            val centres = some.flatMap { listOf(it.centre.x, it.centre.y) }.toFloatArray()
            val numbers = ByteArray(some.size) { images.indexOf(some[it].image).toByte() }
            drawSymbols(centres, numbers, some.size, images)
        }
}
