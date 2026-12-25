// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.map.MapButton
import nl.pe1mew.thingsmapper.map.Margins
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.screen_settings
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun KioskMap(
    parts: MapParts,
    sheet: LayersToggle,
) = Box(Modifier.fillMaxSize()) {
    Row(Modifier.padding(top = LocalMeasures.current.bar)) {
        Box(Modifier.weight(1f).fillMaxHeight()) {
            TheMap(parts, Margins(), Modifier.fillMaxSize())
            Overlay(PaddingValues(0.dp), top = 0.dp) {
                Notices(parts, Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f), Arrangement.spacedBy(AROUND)) {
                        if (parts.state.hasLegend) Legend(isFoldedAtFirst = true)
                        val name = stringResource(Res.string.screen_settings)
                        val place = Modifier.size(LocalMeasures.current.target)
                        MapButton(parts.state.map, Symbol.SETTINGS.vector, name, place) {
                            parts.place.onOpen(Screen.SETTINGS)
                        }
                    }
                    Controls(parts, sheet)
                }
            }
        }
        // Beside the map, so that every change shows at once, and above Stop, which stays within reach
        val layers: (@Composable (Modifier) -> Unit)? =
            if (sheet.isOpen) {
                { LayersSheet(parts.state, parts.onMap, sheet.close, it, isCard = true) }
            } else {
                null
            }
        KioskColumn(parts.home, parts.on, Modifier.width(COLUMN).fillMaxHeight(), layers)
    }
    IndicatorBar(parts.home.indicators, parts.details())
}

private val COLUMN = 300.dp
