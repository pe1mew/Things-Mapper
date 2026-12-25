// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.map.Margins

@Composable
internal fun PhoneMap(
    parts: MapParts,
    sheet: LayersToggle,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val isUpright = maxHeight > maxWidth
    val room = parts.place.room
    val bar = LocalMeasures.current.bar
    var height by remember { mutableIntStateOf(0) }
    val top = with(LocalDensity.current) { (room.calculateTopPadding() + bar).roundToPx() }
    val margins =
        when {
            !sheet.isOpen -> Margins()
            isUpright -> Margins(top = top, bottom = height)
            else -> Margins(right = cardWidth(room))
        }
    TheMap(parts, margins, Modifier.fillMaxSize())
    val below = creditHeight()
    Column(
        Modifier
            .padding(room)
            .padding(top = bar, bottom = below)
            .padding(AROUND)
            .fillMaxSize(),
    ) {
        Notices(parts, Modifier.weight(1f))
        Row(verticalAlignment = Alignment.Bottom) {
            Box(Modifier.weight(1f)) { if (parts.state.hasLegend) Legend(Modifier.padding(end = 6.dp)) }
            RoundPrimaryControl(parts.home.control, parts.on)
            Column(Modifier.weight(1f).padding(start = AROUND), Arrangement.spacedBy(20.dp), Alignment.End) {
                Controls(parts, sheet, hasZoom = false)
                SessionPill(parts, Modifier.padding(bottom = 12.dp))
            }
        }
    }
    IndicatorBar(parts.home.indicators, parts.details(), room = room)
    if (sheet.isOpen && isUpright) {
        val place = Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = maxHeight * MOST_OF_HEIGHT)
        LayersSheet(parts.state, parts.onMap, sheet.close, place.onSizeChanged { height = it.height })
    } else if (sheet.isOpen) {
        LayersCard(parts, sheet, Modifier.padding(room).padding(top = bar, bottom = below))
    }
}

/** How long the session runs and how far it went; opens its statistics. */
@Composable
private fun SessionPill(
    parts: MapParts,
    modifier: Modifier,
) {
    val running = parts.home.live.running ?: return
    val colours = LocalColours.current
    val words = joined(listOf(time(running), distance(parts.state.figures.distance)))
    Box(
        modifier
            .clip(CircleShape)
            .clickable(role = Role.Button) { parts.place.onOpen(Screen.STATISTICS) }
            .heightIn(min = LocalMeasures.current.target),
        Alignment.Center,
    ) {
        val look = Modifier.background(colours.card, CircleShape).border(1.dp, colours.outline, CircleShape)
        val style = MaterialTheme.typography.labelMedium
        val room = look.padding(horizontal = 12.dp, vertical = 7.dp)
        // In two lines with large letters
        Text(words.text(), room, textAlign = TextAlign.Center, style = style, maxLines = 2)
    }
}

private const val MOST_OF_HEIGHT = 0.7f
