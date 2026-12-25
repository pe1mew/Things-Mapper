// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import nl.pe1mew.thingsmapper.core.StartProblem

/** What the map screen gets: its own [state], what it shares with the drive view, and its place on the display. */
@Immutable
internal class MapParts(
    val home: HomeState,
    val state: MapScreenState,
    val on: (HomeEvent) -> Unit,
    val onMap: (MapEvent) -> Unit,
    val place: ScreenPlace,
    /** Leads to where the user can put right what is missing. */
    val onSolve: (StartProblem) -> Unit = {},
)

/** What a tap on the row of an indicator opens: what happened, or the setting that it is about. */
@Composable
internal fun MapParts.details(): (IndicatorKind) -> Unit {
    val isPhone = LocalIsPhone.current
    return { on(home.detailsOf(it, isPhone)) }
}

internal fun HomeState.detailsOf(
    kind: IndicatorKind,
    isPhone: Boolean,
): HomeEvent =
    when (kind) {
        IndicatorKind.LINK if profile == null -> HomeEvent.EditProfile

        // The page also says what the source brings now
        IndicatorKind.POSITION if !isPhone -> HomeEvent.OpenSettings(SettingsPage.MAPPING)

        IndicatorKind.LINK -> HomeEvent.ShowDetails(EventFilter.LINK)

        IndicatorKind.POSITION -> HomeEvent.ShowDetails(EventFilter.POSITION)

        IndicatorKind.UPLOAD -> HomeEvent.ShowDetails(EventFilter.UPLOAD)

        IndicatorKind.PACKET -> HomeEvent.ShowDetails(EventFilter.ALL)
    }

/** Whether *Map layers* is open. */
internal class LayersToggle(
    val isOpen: Boolean,
    val open: (Boolean) -> Unit,
) {
    val close = { open(false) }
}
