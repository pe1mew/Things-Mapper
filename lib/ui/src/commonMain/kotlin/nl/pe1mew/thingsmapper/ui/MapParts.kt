// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable

/** What the map screen gets: its own [state], what it shares with the drive view, and its place on the display. */
@Immutable
internal class MapParts(
    val home: HomeState,
    val state: MapScreenState,
    val on: (HomeEvent) -> Unit,
    val onMap: (MapEvent) -> Unit,
    val place: ScreenPlace,
)

/** Whether *Map layers* is open. */
internal class LayersToggle(
    val isOpen: Boolean,
    val open: (Boolean) -> Unit,
) {
    val close = { open(false) }
}
