// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.tile_age
import nl.pe1mew.thingsmapper.ui.resources.tile_gateways
import nl.pe1mew.thingsmapper.ui.resources.tile_packets
import nl.pe1mew.thingsmapper.ui.resources.tile_rssi
import nl.pe1mew.thingsmapper.ui.resources.tile_snr
import nl.pe1mew.thingsmapper.ui.resources.unit_db
import nl.pe1mew.thingsmapper.ui.resources.unit_dbm
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** One number of the drive view; a dash while there is no [value]. */
private class Figure(
    val name: StringResource,
    val value: Phrase?,
    val unit: StringResource? = null,
    val level: LevelClass? = null,
)

/** The last packet in numbers as large as the room allows, upright in three rows and sideways in two. */
@Composable
internal fun DriveFigures(
    live: LiveView,
    isUpright: Boolean,
    modifier: Modifier = Modifier,
) {
    val last = live.last
    val rssi = Figure(Res.string.tile_rssi, last?.bestRssi?.let(::whole), Res.string.unit_dbm, last?.levelClass)
    val snr = Figure(Res.string.tile_snr, last?.bestSnr?.let(::decimal), Res.string.unit_db)
    val gateways = Figure(Res.string.tile_gateways, last?.let { phrase(it.gateways) })
    val age = Figure(Res.string.tile_age, last?.let { time(live.age) })
    val packets = Figure(Res.string.tile_packets, live.summary?.let { Phrase.Verbatim("${it.measurements}") })
    Column(modifier, Arrangement.spacedBy(GAP)) {
        if (isUpright) {
            val row = Modifier.weight(1f).fillMaxWidth()
            Row(row) { Shown(rssi, LARGEST) }
            Row(row) { Shown(snr, LARGEST) }
        } else {
            Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(GAP)) {
                Shown(rssi, LARGEST, WIDER)
                Shown(snr, LARGEST)
            }
        }
        Row(Modifier.weight(LOWER).fillMaxWidth(), Arrangement.spacedBy(GAP)) {
            Shown(gateways, LARGE)
            Shown(age, LARGE, WIDER)
            Shown(packets, LARGE)
        }
    }
}

@Composable
private fun RowScope.Shown(
    figure: Figure,
    largest: Dp,
    share: Float = 1f,
) {
    val colours = LocalColours.current
    val label = MaterialTheme.typography.bodyMedium.copy(color = colours.onSurfaceVariant)
    val number = MaterialTheme.typography.bodyMedium.copy(lineHeight = LINE.em, fontWeight = FontWeight.Bold)
    Column(Modifier.weight(share).fillMaxHeight().semantics(mergeDescendants = true) {}) {
        ShrinkingText(stringResource(figure.name), label)
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            figure.level?.let {
                val shape = RoundedCornerShape(4.dp)
                val bar =
                    Modifier
                        .padding(end = 10.dp)
                        .padding(vertical = 4.dp)
                        .width(14.dp)
                        .fillMaxHeight()
                Box(bar.background(it.colour, shape).border(1.dp, colours.onSurface, shape))
            }
            // By the room alone: these letters are larger than any setting of the system asks for
            val sizes =
                with(LocalDensity.current) {
                    val most = if (figure.value == null) DASH else largest
                    TextAutoSize.StepBased(LEAST.toSp(), most.toSp(), 2.dp.toSp())
                }
            Row {
                val place = Modifier.weight(1f, fill = false).alignByBaseline()
                Text(figure.value?.text() ?: NOTHING, place, autoSize = sizes, style = number, maxLines = 1)
                figure.unit?.let {
                    val unit = label.copy(fontSize = UNIT)
                    Text(stringResource(it), Modifier.padding(start = 6.dp).alignByBaseline(), style = unit)
                }
            }
        }
    }
}

private const val NOTHING = "—"

/** The minus and three digits need more width than an SNR, and an age more than a count. */
private const val WIDER = 1.25f

/** The height of the lower row beside that of the others. */
private const val LOWER = 0.75f
private const val LINE = 1.1f
private val GAP = 6.dp
private val LEAST = 28.dp

/** Nothing to read there, so nothing that draws the eye. */
private val DASH = 34.dp
private val LARGE = 56.dp
private val LARGEST = 96.dp
private val UNIT = 22.sp
