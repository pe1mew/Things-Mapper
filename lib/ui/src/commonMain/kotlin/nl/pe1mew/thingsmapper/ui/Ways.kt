// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.map.BaseMap

internal data class Models(
    val home: HomeModel,
    val map: MapModel,
    val profiles: ProfilesModel,
    val settings: SettingsModel,
    val diagnostics: DiagnosticsModel,
    val rights: RightsModel,
)

/** From the map and the drive view to the other screens; what leads nowhere else goes to the model of the screen. */
internal class Ways(
    private val models: Models,
    private val onOpen: (Screen) -> Unit,
    private val onHelp: () -> Unit,
) {
    fun on(event: HomeEvent) {
        when (event) {
            is HomeEvent.OpenSettings -> openSettings(event.page)
            HomeEvent.EditProfile -> openProfiles(ProfilesEvent.EditActive)
            HomeEvent.ShowHelp -> onHelp()
            HomeEvent.AllowLocation -> models.rights.on(RightsEvent.Show)
            HomeEvent.Start -> models.rights.on(RightsEvent.Start)
            is HomeEvent.ShowDetails -> openDiagnostics(DiagnosticsAction.Show(event.filter))
            else -> models.home.on(event)
        }
    }

    fun on(event: MapEvent) {
        // There is nothing to show before the user has entered a map
        val isMissing = event == MapEvent.Choose(BaseMap.OWN) && !models.map.state.value.hasOwnMap
        if (isMissing) openSettings(SettingsPage.OWN_MAP) else models.map.on(event)
    }

    fun solve(problem: StartProblem) =
        if (problem == StartProblem.NO_POSITION_SOURCE) {
            openSettings(SettingsPage.MAPPING)
        } else {
            openProfiles(ProfilesEvent.Solve(problem))
        }

    /** The bug report stands ready there. */
    fun report() = openDiagnostics(DiagnosticsAction.OpenReport)

    private fun openDiagnostics(action: DiagnosticsAction) {
        models.diagnostics.on(action)
        onOpen(Screen.DIAGNOSTICS)
    }

    private fun openSettings(page: SettingsPage) {
        models.settings.on(SettingsEvent.Open(page))
        onOpen(Screen.SETTINGS)
    }

    private fun openProfiles(event: ProfilesEvent) {
        models.profiles.on(event)
        onOpen(Screen.PROFILES)
    }
}
