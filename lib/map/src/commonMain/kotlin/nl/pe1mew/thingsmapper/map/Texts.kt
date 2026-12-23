// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import kotlin.math.max

/** At this zoom the first labels show; before that they would name single gateways in a crowd. */
private const val LABEL_ZOOM = 11.0
private val TEXT_SIZE = 12.sp

// In dp (design/gui/map-symbols.svg)
private const val WIDEST_LABEL = 160f
private const val EDGE = 3f
private const val COUNT_HEIGHT = 16f
private const val COUNT_ROOM = 5f
private const val COUNT_STROKE = 1.2f

/** More labels than this are not kept: on a phone each takes up to 70 kB. */
private const val MOST_KEPT = 300

/** A group with more gateways than this shows it with a plus. */
private const val MOST_COUNTED = 99

/** Draws ids and counts, each once. For one thread only: that of the screen, as the fonts are shared with it. */
internal class Texts(
    fonts: FontFamily.Resolver,
    languages: LocaleList,
    private val density: Density,
    private val colours: MapColours,
) {
    private val measurer = TextMeasurer(fonts, languages, density, LayoutDirection.Ltr, cacheSize = 0)
    private val labels = mutableMapOf<String, ImageBitmap>()
    private val counts = mutableMapOf<Captions.Count, ImageBitmap>()

    /** Those of the [markers] on this map. */
    fun captions(
        markers: List<Marker>,
        ids: List<String>,
        camera: Camera,
    ): Captions {
        val single = markers.filter { !it.isGroup && camera.zoom >= LABEL_ZOOM && camera.shows(it) }
        if (labels.size > MOST_KEPT) labels.clear()
        val named =
            single
                .map { it.gateways.first() }
                .filter { ids[it].isNotBlank() }
                .associateWith { labels.getOrPut(ids[it]) { label(ids[it]) } }
        return Captions(named, counts(markers))
    }

    fun counts(markers: List<Marker>): Map<Captions.Count, ImageBitmap> =
        markers
            .filter { it.isGroup }
            .flatMap { listOf(Captions.Count(it.gateways.size, true), Captions.Count(it.gateways.size, false)) }
            .associateWith { counts.getOrPut(it) { count(it) } }

    private fun Camera.shows(marker: Marker): Boolean {
        val at = marker.on(this)
        return at.x >= 0 && at.x < viewport.width && at.y >= 0 && at.y < viewport.height
    }

    /** With an edge in the colour of the surface, so that it can be read on a street or a line. */
    private fun label(id: String): ImageBitmap {
        val text = measure(id, FontWeight.Normal)
        val edge = EDGE * density.density
        val at = Offset(edge / 2, edge / 2)
        return picture(ceil(text.size.width + edge).toInt(), ceil(text.size.height + edge).toInt()) {
            it.translate(at.x, at.y)
            text.multiParagraph.paint(it, colours.surface, drawStyle = Stroke(edge))
            text.multiParagraph.paint(it, colours.outline, drawStyle = Fill)
        }
    }

    private fun count(count: Captions.Count): ImageBitmap {
        val number = if (count.gateways > MOST_COUNTED) "$MOST_COUNTED+" else "${count.gateways}"
        val text = measure(number, FontWeight.Bold)
        val stroke = COUNT_STROKE * density.density
        val height = max(COUNT_HEIGHT * density.density, text.size.height.toFloat())
        val width = max(height, text.size.width + 2 * COUNT_ROOM * density.density)
        val pill =
            Path().apply {
                val corner = CornerRadius(height / 2)
                addRoundRect(RoundRect(stroke, stroke, stroke + width, stroke + height, corner))
            }
        val line = if (count.isLatest) colours.outline else colours.neutral
        return picture(ceil(width + 2 * stroke).toInt(), ceil(height + 2 * stroke).toInt()) {
            it.drawPath(pill, paint(colours.surface))
            it.drawPath(
                pill,
                paint(line).apply {
                    style = PaintingStyle.Stroke
                    strokeWidth = stroke
                },
            )
            it.translate(stroke + (width - text.size.width) / 2, stroke + (height - text.size.height) / 2)
            text.multiParagraph.paint(it, colours.outline)
        }
    }

    private fun paint(colour: Color) =
        Paint().apply {
            color = colour
            isAntiAlias = true
        }

    private fun measure(
        text: String,
        weight: FontWeight,
    ): TextLayoutResult =
        measurer.measure(
            text,
            TextStyle(fontSize = TEXT_SIZE, fontWeight = weight),
            TextOverflow.Ellipsis,
            maxLines = 1,
            constraints = Constraints(maxWidth = (WIDEST_LABEL * density.density).toInt()),
        )
}

/** The texts for a picture of this [camera]. */
internal fun MapState.captions(
    symbols: Symbols,
    camera: Camera,
): Captions {
    val texts = symbols.texts?.takeIf { layers.gateways }
    return texts?.captions(markers().all, scene.gatewayIds, camera) ?: Captions()
}
