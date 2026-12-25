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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import nl.pe1mew.thingsmapper.core.DisplaySettings
import nl.pe1mew.thingsmapper.core.Mapper
import org.jetbrains.compose.resources.stringResource

/**
 * The whole user interface, for every shell. [isDark] is what the theme *Auto* follows: the system, the car or, on
 * the kiosk, the sun (FDS-12.3).
 */
@Composable
public fun ThingsMapperApp(
    app: Mapper,
    report: StartReport,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    isKiosk: Boolean = false,
) {
    val theme by app.settings.observe(DisplaySettings.theme).collectAsState()
    val home = viewModel { HomeModel(app, report, isKiosk) }
    val state by home.state.collectAsState()
    ThingsTheme(theme.isDark(isDark), if (isKiosk) Measures.KIOSK else Measures.USUAL) {
        AppNavigation(isKiosk, state.session, modifier) { screen, room ->
            if (screen.hasPrimaryControl) HomeScreen(state, home::on, room) else Coming(screen, room)
        }
    }
}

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
