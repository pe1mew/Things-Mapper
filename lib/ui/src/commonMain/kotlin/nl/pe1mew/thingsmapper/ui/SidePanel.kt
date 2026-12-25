// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.ago
import nl.pe1mew.thingsmapper.ui.resources.best_and_worst
import nl.pe1mew.thingsmapper.ui.resources.best_worst_level
import nl.pe1mew.thingsmapper.ui.resources.db
import nl.pe1mew.thingsmapper.ui.resources.indicator_packet
import nl.pe1mew.thingsmapper.ui.resources.indicator_position
import nl.pe1mew.thingsmapper.ui.resources.indicator_upload
import nl.pe1mew.thingsmapper.ui.resources.packet_no_gateway
import nl.pe1mew.thingsmapper.ui.resources.packet_none
import nl.pe1mew.thingsmapper.ui.resources.packets
import nl.pe1mew.thingsmapper.ui.resources.position_accuracy
import nl.pe1mew.thingsmapper.ui.resources.position_age
import nl.pe1mew.thingsmapper.ui.resources.position_coordinates
import nl.pe1mew.thingsmapper.ui.resources.position_movement
import nl.pe1mew.thingsmapper.ui.resources.session
import nl.pe1mew.thingsmapper.ui.resources.shortcuts
import nl.pe1mew.thingsmapper.ui.resources.unique_gateways
import nl.pe1mew.thingsmapper.ui.resources.without_position
import org.jetbrains.compose.resources.stringResource

/** Beside the map of the desktop (04 GUI design, SCR-20): what is live, and below it the primary control. */
@Composable
internal fun SidePanel(
    home: HomeState,
    figures: SessionFigures,
    on: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = LocalColours.current
    Column(modifier.background(colours.surface).fillMaxHeight()) {
        val cards =
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(12.dp)
        Column(cards, Arrangement.spacedBy(12.dp)) {
            PacketCard(home.live)
            if (home.live.running != null) SessionCard(home.live, figures)
            home.live.fix?.let { PositionCard(it, time(home.live.fixAge)) }
        }
        HorizontalDivider(color = colours.outline)
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            WidePrimaryControl(home.control, on, Modifier.fillMaxWidth())
            val style = MaterialTheme.typography.labelMedium
            val words = stringResource(Res.string.shortcuts)
            Text(words, Modifier.padding(top = 8.dp), colours.onSurfaceVariant, style = style)
        }
    }
}

@Composable
private fun PacketCard(live: LiveView) {
    val last = live.last
    if (last == null) {
        PanelCard(phrase(Res.string.indicator_packet)) { Quiet(phrase(Res.string.packet_none)) }
        return
    }
    val at = last.receptionTime ?: last.receivedAt
    val time = joined(listOf(exactTime(at), phrase(Res.string.ago, time(live.age))))
    PanelCard(phrase(Res.string.indicator_packet), time) {
        last.words()?.let { Quiet(it) }
        if (last.receptions.isEmpty()) Quiet(phrase(Res.string.packet_no_gateway))
        last.strongestFirst().forEach { ReceptionRow(it) }
    }
}

private fun Measurement.strongestFirst() = receptions.sortedByDescending { it.level?.value ?: Double.NEGATIVE_INFINITY }

@Composable
private fun ReceptionRow(reception: Reception) {
    val style = MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        GatewaySymbol(LevelClass.of(reception.level))
        Text(reception.gatewayId, Modifier.weight(1f), style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val rssi = reception.rssi?.let { dbm(it.value) }
        Text(rssi?.text().orEmpty(), Modifier.widthIn(min = 72.dp), style = style, textAlign = TextAlign.End)
        val snr = reception.snr?.let { phrase(Res.string.db, decimal(it.value)) }
        Text(snr?.text().orEmpty(), Modifier.widthIn(min = 60.dp), style = style, textAlign = TextAlign.End)
    }
}

/** The diamond of the map in the colour of a level. */
@Composable
private fun GatewaySymbol(level: LevelClass) {
    val outline = LocalColours.current.onSurface
    Canvas(Modifier.size(14.dp)) {
        val edge = 1.dp.toPx()
        val diamond =
            Path().apply {
                moveTo(size.width / 2, edge)
                lineTo(size.width - edge, size.height / 2)
                lineTo(size.width / 2, size.height - edge)
                lineTo(edge, size.height / 2)
                close()
            }
        drawPath(diamond, level.colour)
        drawPath(diamond, outline, style = Stroke(edge))
    }
}

@Composable
private fun SessionCard(
    live: LiveView,
    figures: SessionFigures,
) {
    val route = listOfNotNull(live.running?.let(::time), distance(figures.distance))
    PanelCard(phrase(Res.string.session), joined(route)) {
        live.summary?.let {
            val without = (it.measurements - it.withPosition).toInt()
            val count = Phrase.Verbatim("${it.measurements}")
            val packets = if (without == 0) count else phrase(Res.string.without_position, count, phrase(without))
            Line(phrase(Res.string.packets), packets)
        }
        Line(phrase(Res.string.unique_gateways), phrase(figures.gateways))
        if (figures.best != null && figures.worst != null) {
            val levels = phrase(Res.string.best_and_worst, whole(figures.best.value), dbm(figures.worst.value))
            Line(phrase(Res.string.best_worst_level), levels)
        }
        live.summary?.uploadWords()?.let { Line(phrase(Res.string.indicator_upload), it) }
    }
}

@Composable
private fun PositionCard(
    fix: Fix,
    age: Phrase,
) = PanelCard(phrase(Res.string.indicator_position), fix.source.words()) {
    Line(phrase(Res.string.position_coordinates), fix.coordinates())
    Line(phrase(Res.string.position_accuracy), fix.quality())
    fix.movement()?.let { Line(phrase(Res.string.position_movement), it) }
    Line(phrase(Res.string.position_age), age)
}

@Composable
private fun PanelCard(
    title: Phrase,
    beside: Phrase? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colours = LocalColours.current
    val shape = RoundedCornerShape(12.dp)
    val look = Modifier.fillMaxWidth().background(colours.card, shape).border(1.dp, colours.outline, shape)
    Column(look.padding(horizontal = 14.dp, vertical = 12.dp), Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Text(title.text(), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1)
            beside?.let { Quiet(it) }
        }
        content()
    }
}

@Composable
private fun Quiet(phrase: Phrase) =
    Text(phrase.text(), color = LocalColours.current.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)

@Composable
private fun Line(
    name: Phrase,
    value: Phrase,
) {
    val style = MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Text(name.text(), color = LocalColours.current.onSurfaceVariant, style = style)
        Text(value.text(), Modifier.weight(1f), style = style, textAlign = TextAlign.End)
    }
}
