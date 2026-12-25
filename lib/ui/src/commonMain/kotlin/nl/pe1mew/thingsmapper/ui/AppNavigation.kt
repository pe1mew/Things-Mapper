// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

/** The [screens] of the application with one frame around them that stays while they change. */
@Composable
internal fun AppNavigation(
    isKiosk: Boolean,
    session: SessionLine?,
    modifier: Modifier = Modifier,
    controller: NavHostController = rememberNavController(),
    insets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
    screens: @Composable (Screen, ScreenPlace) -> Unit,
) {
    val screen = controller.screen()
    BoxWithConstraints(modifier) {
        val state = FrameState(AppLayout.of(maxWidth, maxHeight, isKiosk), screen, session)
        AppFrame(state, controller::open, insets) { room ->
            val place = ScreenPlace(state.layout, room, controller::open)
            // Without moving pictures, which a Raspberry Pi shows as a few jerks
            NavHost(
                controller,
                startDestination = Screen.MAP.route,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
            ) {
                Screen.entries.forEach { screen -> composable(screen.route) { screens(screen, place) } }
            }
        }
    }
}

/** The one that is open. */
@Composable
internal fun NavHostController.screen(): Screen {
    val entry by currentBackStackEntryAsState()
    return Screen.entries.firstOrNull { it.route == entry?.destination?.route } ?: Screen.MAP
}

/** *Back* leads to the map from every screen of the navigation, and each keeps what was open in it. */
internal fun NavHostController.open(screen: Screen) {
    navigate(screen.route) {
        popUpTo(Screen.MAP.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
