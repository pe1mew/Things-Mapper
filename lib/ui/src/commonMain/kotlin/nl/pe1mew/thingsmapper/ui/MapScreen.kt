// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.awaitCancellation

/** The map with what lies on it and beside it (04 GUI design, SCR-02, SCR-20 and SCR-30). */
@Composable
internal fun MapScreen(
    parts: MapParts,
    hasLayersAtFirst: Boolean = false,
) {
    var isOpen by rememberSaveable { mutableStateOf(hasLayersAtFirst) }
    val sheet = LayersToggle(isOpen) { isOpen = it }
    val style = parts.state.baseMap.style(LocalColours.current.isDark)
    LaunchedEffect(style, parts.state.tiles) { parts.onMap(MapEvent.Draw(style)) }
    WhileShown(Unit, Unit) {
        try {
            parts.onMap(MapEvent.Look(isShown = true))
            awaitCancellation()
        } finally {
            parts.onMap(MapEvent.Look(isShown = false))
        }
    }
    BackCloses(isOpen, sheet.close)
    when (parts.place.layout) {
        AppLayout.PHONE -> PhoneMap(parts, sheet)
        AppLayout.DESKTOP -> MapKeys(parts, { isOpen = !isOpen }) { DesktopMap(parts, sheet) }
        AppLayout.KIOSK -> KioskMap(parts, sheet)
    }
}
