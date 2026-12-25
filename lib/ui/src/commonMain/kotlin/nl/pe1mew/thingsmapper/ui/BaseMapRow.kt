// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.map.BaseMap
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.base_map_grey
import nl.pe1mew.thingsmapper.ui.resources.base_map_night
import nl.pe1mew.thingsmapper.ui.resources.base_map_own
import nl.pe1mew.thingsmapper.ui.resources.base_map_standard
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal val BaseMap.title: StringResource
    get() =
        when (this) {
            BaseMap.STANDARD -> Res.string.base_map_standard
            BaseMap.GREY -> Res.string.base_map_grey
            BaseMap.NIGHT -> Res.string.base_map_night
            BaseMap.OWN -> Res.string.base_map_own
        }

/** The base maps as small pictures, the [chosen] one with a tick (04 GUI design, SCR-02). */
@Composable
internal fun BaseMapRow(
    chosen: BaseMap,
    onChoose: (BaseMap) -> Unit,
) {
    // The large letters of the kiosk need more room than a quarter of the width
    val isWide = LocalMeasures.current == Measures.KIOSK
    val gap = if (isWide) NARROW_GAP else GAP
    Column(Modifier.selectableGroup(), Arrangement.spacedBy(gap)) {
        for (line in choices.chunked(if (isWide) 2 else choices.size)) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (choice in line) {
                    val isChosen = choice.baseMap == chosen
                    val choose =
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .selectable(isChosen, role = Role.RadioButton) { onChoose(choice.baseMap) }
                    if (isWide) NameBeside(choice, isChosen, choose) else NameBelow(choice, isChosen, choose)
                }
            }
        }
    }
}

@Composable
private fun NameBelow(
    choice: Choice,
    isChosen: Boolean,
    modifier: Modifier,
) = Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Picture(choice.sample, isChosen, Modifier.fillMaxWidth().height(PICTURE).edge(isChosen))
    Name(choice, Modifier.padding(top = 4.dp))
}

@Composable
private fun NameBeside(
    choice: Choice,
    isChosen: Boolean,
    modifier: Modifier,
) = Row(modifier.edge(isChosen), verticalAlignment = Alignment.CenterVertically) {
    Picture(choice.sample, isChosen, Modifier.size(30.dp, LOW_PICTURE))
    Box(Modifier.weight(1f).padding(horizontal = 4.dp), Alignment.Center) { Name(choice) }
}

@Composable
private fun Modifier.edge(isChosen: Boolean): Modifier {
    val colours = LocalColours.current
    val (line, colour) = if (isChosen) 3.dp to colours.primary else 1.dp to colours.outline
    val shape = RoundedCornerShape(8.dp)
    return clip(shape).border(line, colour, shape)
}

/** Not in bold: the border and the tick say it, and there is no room for wide letters on the kiosk. */
@Composable
private fun Name(
    choice: Choice,
    modifier: Modifier = Modifier,
) {
    val style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal)
    ShrinkingText(stringResource(choice.baseMap.title), style, modifier)
}

@Composable
private fun Picture(
    sample: Sample,
    isChosen: Boolean,
    modifier: Modifier,
) = Box(modifier) {
    val colours = LocalColours.current
    // Behind the border
    Canvas(Modifier.fillMaxSize()) { drawSample(sample) }
    if (isChosen) {
        val place = Modifier.align(Alignment.TopEnd).padding(6.dp).size(18.dp)
        Box(place.background(colours.primary, CircleShape), Alignment.Center) {
            Icon(Symbol.TICK.vector, null, Modifier.size(14.dp), colours.onPrimary)
        }
    }
}

@Immutable
private class Sample(
    val ground: Color,
    val water: Color,
    val street: Color,
    val road: Color,
)

private class Choice(
    val baseMap: BaseMap,
    val sample: Sample,
)

private val choices =
    listOf(
        Choice(
            BaseMap.STANDARD,
            Sample(Color(0xFFEEF1F4), Color(0xFFCFE3EE), Color(0xFFDDE1E5), Color(0xFFC7CCD1)),
        ),
        Choice(
            BaseMap.GREY,
            Sample(Color(0xFFECECEC), Color(0xFFCFCFCF), Color(0xFFD9D9D9), Color(0xFFBDBDBD)),
        ),
        Choice(
            BaseMap.NIGHT,
            Sample(Color(0xFF0D1013), Color(0xFF12202B), Color(0xFF24292F), Color(0xFF3A4048)),
        ),
        Choice(
            BaseMap.OWN,
            Sample(Color(0xFFE6EEDC), Color(0xFFB9D7DB), Color(0xFFC9D6B8), Color(0xFFD9B98A)),
        ),
    )

/** A few streets and some water, in the colours of a base map. */
private fun DrawScope.drawSample(sample: Sample) {
    fun line(
        from: Pair<Float, Float>,
        to: Pair<Float, Float>,
        colour: Color,
        width: Float,
    ) = drawLine(
        colour,
        Offset(from.first * size.width, from.second * size.height),
        Offset(to.first * size.width, to.second * size.height),
        width * density,
    )
    drawRect(sample.ground)
    drawRect(sample.water, Offset(0f, WATER * size.height), Size(size.width, size.height))
    for (y in streets) line(0f to y, 1f to y + SLOPE, sample.street, STREET)
    for (x in streets) line(x to 0f, x + 2 * SLOPE to 1f, sample.street, STREET)
    for ((from, to) in roads) line(from, to, sample.road, ROAD)
}

private val streets = listOf(0.1f, 0.35f, 0.6f, 0.85f)
private val roads = listOf((0f to 0.3f) to (1f to 0.4f), (0.24f to 0f) to (0.6f to 1f), (0f to 0.8f) to (1f to 0.66f))
private const val WATER = 0.88f
private const val SLOPE = 0.05f
private const val STREET = 1.2f
private const val ROAD = 2.8f

private val GAP = 10.dp
private val NARROW_GAP = 8.dp
private val PICTURE = 56.dp
private val LOW_PICTURE = 44.dp
