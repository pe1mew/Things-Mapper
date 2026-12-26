// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.close
import nl.pe1mew.thingsmapper.ui.resources.layer_gateways
import nl.pe1mew.thingsmapper.ui.resources.layer_legend
import nl.pe1mew.thingsmapper.ui.resources.layer_lines
import nl.pe1mew.thingsmapper.ui.resources.layer_points
import nl.pe1mew.thingsmapper.ui.resources.layer_track
import nl.pe1mew.thingsmapper.ui.resources.map_layers
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * *Map layers* (04 GUI design, SCR-02): every choice works at once, on the map that stays in view. As a sheet from
 * below it has a grip and closes with a swipe down; as a card it has the cross alone.
 */
@Composable
internal fun LayersSheet(
    state: MapScreenState,
    on: (MapEvent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    isCard: Boolean = false,
) {
    val colours = LocalColours.current
    val shape = if (isCard) RoundedCornerShape(12.dp) else RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    val scroll = rememberScrollState()
    var down by remember { mutableFloatStateOf(0f) }
    val enough = with(LocalDensity.current) { ENOUGH.toPx() }
    val drag = rememberDraggableState { down = (down + it).coerceAtLeast(0f) }
    val swipe =
        Modifier.draggable(drag, Orientation.Vertical, onDragStopped = { if (down > enough) onClose() else down = 0f })
    Column(
        modifier
            .offset { IntOffset(0, down.roundToInt()) }
            .clip(shape)
            .background(colours.card)
            .border(1.dp, colours.outline, shape)
            .then(if (isCard) Modifier else swipe)
            // Only where not everything fits, or the swipe would end here
            .verticalScroll(scroll, enabled = scroll.maxValue > 0)
            .padding(start = SIDE, end = SIDE, bottom = SIDE),
    ) {
        if (!isCard) {
            val grip = Modifier.padding(top = 8.dp).size(40.dp, 4.dp).background(colours.outline, CircleShape)
            Box(grip.align(Alignment.CenterHorizontally))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.map_layers),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
            )
            IconButton(onClose, Modifier.offset(x = 12.dp).size(LocalMeasures.current.target)) {
                Icon(Symbol.CLOSE.vector, stringResource(Res.string.close), tint = colours.onSurfaceVariant)
            }
        }
        BaseMapRow(state.baseMap) { on(MapEvent.Choose(it)) }
        val layers =
            with(state) {
                listOf(
                    Layer(MapSettings.points, Res.string.layer_points, layers.points),
                    Layer(MapSettings.lines, Res.string.layer_lines, layers.lines),
                    Layer(MapSettings.track, Res.string.layer_track, layers.track),
                    Layer(MapSettings.gateways, Res.string.layer_gateways, layers.gateways),
                    Layer(MapSettings.legend, Res.string.layer_legend, hasLegend),
                )
            }
        Column(Modifier.padding(top = GAP), Arrangement.spacedBy(GAP)) {
            // Three beside each other, because the kiosk has no room for a third row above *Stop*
            for (row in layers.chunked(IN_A_ROW)) {
                Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
                    for (layer in row) LayerSwitch(layer, { on(MapEvent.Switch(layer.key)) }, Modifier.weight(1f))
                }
            }
        }
    }
}

private class Layer(
    val key: SettingKey<Boolean>,
    val name: StringResource,
    val isOn: Boolean,
)

/** With a box that is ticked, so that colour is not the only cue. */
@Composable
private fun LayerSwitch(
    layer: Layer,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colours = LocalColours.current
    val shape = RoundedCornerShape(12.dp)
    val (line, colour) = if (layer.isOn) 2.dp to colours.primary else 1.dp to colours.outline
    val look =
        modifier
            .clip(shape)
            .border(line, colour, shape)
            .toggleable(layer.isOn, role = Role.Checkbox) { onClick() }
            .heightIn(min = LocalMeasures.current.target)
    val content: @Composable () -> Unit = {
        val box = RoundedCornerShape(4.dp)
        val ground = if (layer.isOn) colours.primary else Color.Transparent
        val edge = if (layer.isOn) colours.primary else colours.onSurfaceVariant
        Box(Modifier.size(22.dp).background(ground, box).border(2.dp, edge, box), Alignment.Center) {
            if (layer.isOn) Icon(Symbol.TICK.vector, null, Modifier.size(18.dp), colours.onPrimary)
        }
        val weight = if (layer.isOn) FontWeight.Bold else FontWeight.Normal
        val style = MaterialTheme.typography.bodyMedium.copy(fontWeight = weight)
        ShrinkingText(stringResource(layer.name), style)
    }
    if (LocalMeasures.current == Measures.KIOSK) {
        // Its large letters need the whole width
        Column(look.padding(6.dp), Arrangement.SpaceEvenly, Alignment.CenterHorizontally) { content() }
    } else {
        val beside = Arrangement.spacedBy(8.dp)
        Row(look.padding(horizontal = 10.dp), beside, Alignment.CenterVertically) { content() }
    }
}

private val SIDE = 16.dp
private val GAP = 10.dp
private const val IN_A_ROW = 3
private val ENOUGH = 64.dp
