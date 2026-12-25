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
    val sun = viewModel { SunModel(app) }
    val isNight by sun.isNight.collectAsState()
    val state by home.state.collectAsState()
    val profilesState by profiles.state.collectAsState()
    val mapState by map.state.collectAsState()
    LaunchedEffect(shell) { shell.fingers.collect { mapState.map.touched(it) } }
    val controller = rememberNavController()
    // With the navigation below it, which would be as bright as a white drive view (FDS-9.3)
    val isDriveAtNight = isNight && controller.screen() == Screen.DRIVE
    ThingsTheme(theme.isDark(isDark) || isDriveAtNight, if (shell.isKiosk) Measures.KIOSK else Measures.USUAL) {
        CompositionLocalProvider(LocalIsPhone provides (app.app.platform in phones)) {
            AppNavigation(shell.isKiosk, state.session, modifier, controller) { screen, place ->
                val solve = { problem: StartProblem ->
                    profiles.on(ProfilesEvent.Solve(problem))
                    place.onOpen(Screen.PROFILES)
                }
                when (screen) {
                    Screen.MAP -> MapScreen(MapParts(state, mapState, home::on, map::on, place, solve))
                    Screen.DRIVE -> DriveScreen(state, home::on, place.room)
                    Screen.PROFILES -> ProfilesScreen(profilesState, profiles::on, place, profiles.transfer)
                    else -> Coming(screen, place.room)
                }
            }
        }
    }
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
