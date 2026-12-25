// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.tile_age
import nl.pe1mew.thingsmapper.ui.resources.tile_gateways
import nl.pe1mew.thingsmapper.ui.resources.tile_rssi
import nl.pe1mew.thingsmapper.ui.resources.tile_snr
import nl.pe1mew.thingsmapper.ui.resources.unit_db
import nl.pe1mew.thingsmapper.ui.resources.unit_dbm
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Beside the map of the kiosk (04 GUI design, SCR-30): four figures, the session and the primary control. */
@Composable
internal fun KioskColumn(
    home: HomeState,
    on: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
    /** In place of the figures; the primary control stays. */
    sheet: (@Composable (Modifier) -> Unit)? = null,
) {
    Column(modifier.background(LocalColours.current.surface).padding(GAP), Arrangement.spacedBy(GAP)) {
        val place = Modifier.weight(1f).fillMaxWidth()
        if (sheet != null) sheet(place) else Figures(home.live, place)
        WidePrimaryControl(home.control, on, Modifier.fillMaxWidth(), CONTROL, isShort = true)
    }
}

@Composable
private fun Figures(
    live: LiveView,
    modifier: Modifier,
) {
    val last = live.last
    val rssi = last?.bestRssi?.let(::whole)
    val snr = last?.bestSnr?.let(::decimal)
    val age = last?.let { time(live.age) }
    Column(modifier, Arrangement.spacedBy(GAP)) {
        val row = Modifier.weight(1f).fillMaxWidth()
        Row(row, Arrangement.spacedBy(GAP)) {
            val tile = Modifier.weight(1f).fillMaxHeight()
            KioskTile(Res.string.tile_rssi, rssi, tile, Res.string.unit_dbm, last?.levelClass)
            KioskTile(Res.string.tile_snr, snr, tile, Res.string.unit_db)
        }
        Row(row, Arrangement.spacedBy(GAP)) {
            val tile = Modifier.weight(1f).fillMaxHeight()
            KioskTile(Res.string.tile_gateways, last?.let { phrase(it.gateways) }, tile)
            KioskTile(Res.string.tile_age, age, tile)
        }
        live.running?.let { SessionRow(live, time(it)) }
    }
}

@Composable
private fun KioskTile(
    name: StringResource,
    figure: Phrase?,
    modifier: Modifier,
    unit: StringResource? = null,
    level: LevelClass? = null,
) {
    val colours = LocalColours.current
    val label = MaterialTheme.typography.labelMedium
    Column(modifier.card().padding(horizontal = 10.dp, vertical = 8.dp)) {
        ShrinkingText(stringResource(name), label.copy(color = colours.onSurfaceVariant))
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            level?.let {
                val shape = RoundedCornerShape(3.dp)
                val bar = Modifier.padding(end = 6.dp).width(10.dp).height(38.dp)
                Box(bar.background(it.colour, shape).border(1.dp, colours.onSurface, shape))
            }
            Text(
                figure?.text() ?: NOTHING,
                autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = 48.sp, stepSize = 2.sp),
                style = label.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
        unit?.let { Text(stringResource(it), color = colours.onSurfaceVariant, style = label, maxLines = 1) }
    }
}

@Composable
private fun SessionRow(
    live: LiveView,
    running: Phrase,
) {
    val words = joined(listOf(packets(live.summary?.measurements ?: 0), running))
    Row(
        Modifier.fillMaxWidth().card().padding(horizontal = 10.dp, vertical = 6.dp),
        Arrangement.spacedBy(8.dp),
        Alignment.CenterVertically,
    ) {
        Icon(Symbol.SESSIONS.vector, null, tint = LocalColours.current.onSurfaceVariant)
        Text(words.text(), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Modifier.card(): Modifier {
    val shape = RoundedCornerShape(12.dp)
    return background(LocalColours.current.card, shape).border(1.dp, LocalColours.current.outline, shape)
}

private const val NOTHING = "—"
private val GAP = 8.dp
private val CONTROL = 84.dp
