// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.map.Margins
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.no_encryption
import nl.pe1mew.thingsmapper.ui.resources.status_profile

@Composable
internal fun DesktopMap(
    parts: MapParts,
    sheet: LayersToggle,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val panel = (maxWidth * PANEL).coerceIn(NARROW_PANEL, WIDE_PANEL)
    val room = parts.place.room
    Column {
        Row(Modifier.weight(1f)) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                val margins = if (sheet.isOpen) Margins(right = cardWidth(PaddingValues(end = BESIDE))) else Margins()
                TheMap(parts, margins, Modifier.fillMaxSize())
                val top = PaddingValues(top = room.calculateTopPadding())
                val beside = if (sheet.isOpen) LAYERS_CARD + AROUND * 2 else AROUND
                Overlay(top) {
                    Notices(parts, Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Box(Modifier.weight(1f)) {
                            if (parts.state.hasLegend) Legend(Modifier.padding(end = beside), isInOneRow = true)
                        }
                        Controls(parts, sheet)
                    }
                }
                IndicatorBar(parts.home.indicators, parts.details(), room = top)
                if (sheet.isOpen) {
                    val place = Modifier.padding(top).padding(top = LocalMeasures.current.bar, end = BESIDE)
                    LayersCard(parts, sheet, place.padding(bottom = creditHeight()))
                }
            }
            VerticalDivider(color = LocalColours.current.outline)
            val end = room.calculateEndPadding(LocalLayoutDirection.current)
            val place = Modifier.padding(top = room.calculateTopPadding(), end = end)
            SidePanel(parts.home, parts.state.figures, parts.on, place.width(panel))
        }
        HorizontalDivider(color = LocalColours.current.outline)
        StatusBar(parts, Modifier.padding(bottom = room.calculateBottomPadding()))
    }
}

@Composable
private fun StatusBar(
    parts: MapParts,
    modifier: Modifier,
) {
    val colours = LocalColours.current
    val style = MaterialTheme.typography.labelMedium
    Row(
        Modifier
            .fillMaxWidth()
            .background(colours.card)
            .then(modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        Arrangement.spacedBy(16.dp),
    ) {
        val profile =
            parts.home.profile
                ?.words()
                ?.text()
                .orEmpty()
        val cut = TextOverflow.Ellipsis
        Text(profile, Modifier.weight(1f), colours.onSurfaceVariant, style = style, maxLines = 1, overflow = cut)
        Text(parts.home.version, color = colours.onSurfaceVariant, style = style, maxLines = 1)
    }
}

/** Such as "Profile: my-app · The Things Stack · TLS". */
private fun Profile.words(): Phrase {
    // The names of the products, the same in every language
    val server = if (type == NetworkServerType.TTS_V3) "The Things Stack" else "ChirpStack" // no text
    val security = if (tls) Phrase.Verbatim("TLS") else phrase(Res.string.no_encryption) // no text
    return joined(listOf(phrase(Res.string.status_profile, Phrase.Verbatim(name)), Phrase.Verbatim(server), security))
}

/** The controls of the map stay beside the card. */
private val BESIDE = 60.dp
private const val PANEL = 0.29f
private val NARROW_PANEL = 320.dp
private val WIDE_PANEL = 400.dp
