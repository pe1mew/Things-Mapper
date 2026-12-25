// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.collect
import nl.pe1mew.thingsmapper.core.DisplaySettings
import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.map.BaseMap
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.map.WebMercator
import nl.pe1mew.thingsmapper.map.touched
import org.jetbrains.compose.resources.stringResource

/**
 * The whole user interface, for every shell. [isDark] is what the theme *Auto* follows: the system, the car or, on
 * the kiosk, the sun (FDS-12.3).
 */
@Composable
public fun ThingsMapperApp(
    shell: Shell,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val app = shell.mapper
    val theme by app.settings.observe(DisplaySettings.theme).collectAsState()
    val home = viewModel { HomeModel(app, shell.report, shell.isKiosk) }
    val map = viewModel { MapModel(app, shell.tiles) }
    val profiles = viewModel { ProfilesModel(app, shell.files) }
    val settings = viewModel { SettingsModel(app, shell.tiles.store) }
    val sun = viewModel { SunModel(app) }
    val isNight by sun.isNight.collectAsState()
    val state by home.state.collectAsState()
    val profilesState by profiles.state.collectAsState()
    val mapState by map.state.collectAsState()
    val settingsState by settings.state.collectAsState()
    LaunchedEffect(shell) { shell.fingers.collect { mapState.map.touched(it) } }
    val controller = rememberNavController()
    // With the navigation below it, which would be as bright as a white drive view (FDS-9.3)
    val isDriveAtNight = isNight && controller.screen() == Screen.DRIVE
    ThingsTheme(theme.isDark(isDark) || isDriveAtNight, if (shell.isKiosk) Measures.KIOSK else Measures.USUAL) {
        CompositionLocalProvider(LocalIsPhone provides (app.app.platform in phones)) {
            AppNavigation(shell.isKiosk, state.session, modifier, controller) { screen, place ->
                val openSettings = { page: SettingsPage ->
                    settings.on(SettingsEvent.Open(page))
                    place.onOpen(Screen.SETTINGS)
                }
                val solve = { problem: StartProblem ->
                    if (problem == StartProblem.NO_POSITION_SOURCE) {
                        openSettings(SettingsPage.MAPPING)
                    } else {
                        profiles.on(ProfilesEvent.Solve(problem))
                        place.onOpen(Screen.PROFILES)
                    }
                }
                val onMap = { event: MapEvent ->
                    val isMissing = event == MapEvent.Choose(BaseMap.OWN) && !mapState.hasOwnMap
                    if (isMissing) openSettings(SettingsPage.OWN_MAP) else map.on(event)
                }
                when (screen) {
                    Screen.MAP -> {
                        MapScreen(MapParts(state, mapState, home::on, onMap, place, solve))
                    }

                    Screen.DRIVE -> {
                        DriveScreen(state, home::on, place.room)
                    }

                    Screen.PROFILES -> {
                        ProfilesScreen(profilesState, profiles::on, place, profiles.transfer)
                    }

                    Screen.SETTINGS -> {
                        SettingsScreen(
                            settingsParts(settingsState, settings::on, place, state, mapState),
                        )
                    }

                    else -> {
                        Coming(screen, place.room)
                    }
                }
            }
        }
    }
}

private fun settingsParts(
    state: SettingsState,
    on: (SettingsEvent) -> Unit,
    place: ScreenPlace,
    home: HomeState,
    map: MapScreenState,
) = SettingsParts(state, on, place, home.live.summary?.uploadWords()) {
    val camera = map.map.camera
    // Before that it shows the whole world
    val hasPlace = state.values[MapSettings.view].isNotEmpty()
    if (hasPlace) WebMercator.lat(camera.y) to WebMercator.lon(camera.x) else null
}

private val phones = setOf("android", "ios") // no text

/** In place of a screen that is not built yet (WP-2.11, fourth step). */
@Composable
private fun Coming(
    screen: Screen,
    room: PaddingValues,
) {
    Box(Modifier.fillMaxSize().padding(room), Alignment.Center) {
        Text(stringResource(screen.title), style = MaterialTheme.typography.headlineSmall)
    }
}
