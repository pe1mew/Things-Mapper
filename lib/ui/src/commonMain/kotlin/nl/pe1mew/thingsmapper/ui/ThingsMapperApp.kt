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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.collect
import nl.pe1mew.thingsmapper.core.DisplaySettings
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.OnboardingStep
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
    /** Whether the page is dark, for the bars of the system around it. */
    onTheme: (isDark: Boolean) -> Unit = {},
) {
    val app = shell.mapper
    val theme by app.settings.observe(DisplaySettings.theme).whileShown()
    val models = models(shell)
    val (home, map, profiles) = models
    val settings = models.settings
    val rights = models.rights
    val onboarding = onboarding(shell, models)
    val first by onboarding.state.whileShown()
    val sun = viewModel { SunModel(app) }
    val isNight by sun.isNight.whileShown()
    val state by home.state.whileShown()
    val profilesState by profiles.state.whileShown()
    val mapState by map.state.whileShown()
    val settingsState by settings.state.whileShown()
    val step by rights.state.whileShown()
    LaunchedEffect(shell) { shell.system.fingers.collect { mapState.map.touched(it) } }
    val controller = rememberNavController()
    // With the navigation below it, which would be as bright as a white drive view (FDS-9.3)
    val isPageDark = theme.isDark(isDark) || (isNight && controller.screen() == Screen.DRIVE)
    SideEffect { onTheme(isPageDark) }
    ThingsTheme(isPageDark, if (shell.isKiosk) Measures.KIOSK else Measures.USUAL) {
        CompositionLocalProvider(LocalIsPhone provides (app.app.platform in phones)) {
            if (first.step != OnboardingStep.DONE) {
                // Behind it nothing asks for the map or the position yet
                FirstStart(onboarding, settings, rights.takeIf { shell.system.rights != null })
                return@CompositionLocalProvider
            }
            var showsHelp by rememberSaveable { mutableStateOf(false) }
            if (showsHelp) HelpSheet(GPS_STEP) { showsHelp = false }
            AppNavigation(shell.isKiosk, state.session, modifier.shown(app, state, step), controller) { screen, place ->
                val ways = Ways(models, place.onOpen) { showsHelp = true }
                when (screen) {
                    Screen.MAP -> {
                        MapScreen(MapParts(state, mapState, ways::on, ways::on, place, ways::solve))
                    }

                    Screen.DRIVE -> {
                        DriveScreen(state, ways::on, place.room, figures = mapState.figures)
                    }

                    Screen.PROFILES -> {
                        ProfilesScreen(profilesState, profiles::on, place, profiles.transfer)
                    }

                    Screen.SETTINGS -> {
                        SettingsScreen(settingsParts(settingsState, settings::on, place, state, mapState))
                    }

                    Screen.DIAGNOSTICS -> {
                        Diagnostics(models.diagnostics, SettingsParts(settingsState, settings::on, place))
                    }

                    Screen.ABOUT -> {
                        val report = ways::report.takeIf { shell.system.files != null }
                        AboutScreen(AboutParts(app.app, settingsState.facts, place, report))
                    }

                    else -> {
                        Coming(screen, place.room)
                    }
                }
            }
            RightsPage(step, on = rights::on)
        }
    }
}

@Composable
private fun models(shell: Shell): Models {
    val app = shell.mapper
    val home = viewModel { HomeModel(app, shell.report, shell.isKiosk) }
    return Models(
        home,
        viewModel { MapModel(app, shell.tiles) },
        viewModel { ProfilesModel(app, shell.system) },
        viewModel { SettingsModel(app, shell.tiles.store, shell.system.cue) },
        viewModel { DiagnosticsModel(app, shell.system.files, shell.report.logs) },
        viewModel { RightsModel(app, shell.system.rights, home::on) },
    )
}

@Composable
private fun onboarding(
    shell: Shell,
    models: Models,
) = viewModel {
    val isReady = { models.home.on(HomeEvent.Introduced(true)) }
    OnboardingModel(shell.mapper, shell.system, shell.isKiosk, models.rights, isReady)
}

@Composable
private fun FirstStart(
    onboarding: OnboardingModel,
    settings: SettingsModel,
    /** Null on a computer. */
    rights: RightsModel?,
) {
    val state by onboarding.state.whileShown()
    val values by settings.state.whileShown()
    val nowhere = ScreenPlace(AppLayout.PHONE, PaddingValues()) {}
    val parts = OnboardingParts(state, onboarding::on, SettingsParts(values, settings::on, nowhere))
    val permissions: (@Composable () -> Unit)? =
        rights?.let {
            {
                val step by it.state.whileShown()
                RightsPage(step, parts.back, it::on)
            }
        }
    Onboarding(parts, onboarding.transfer, permissions)
}

/** Only while it is open does it need the receiver. */
@Composable
private fun Diagnostics(
    model: DiagnosticsModel,
    settings: SettingsParts,
) {
    val details by model.state.whileShown()
    DiagnosticsScreen(details, model::on, settings)
}

/** A screen reader finds nothing behind the [step] that covers the screen. */
private fun Modifier.behind(step: RightsState) = if (step.need == null) this else clearAndSetSemantics {}

/** The system lets go of its screen by itself when the app is not in front. */
@Composable
private fun Modifier.shown(
    app: Mapper,
    home: HomeState,
    step: RightsState,
): Modifier {
    val isWanted by app.settings.observe(DisplaySettings.keepScreenOn).whileShown()
    val isKeptOn = keepsScreenOn(app.app.platform, isWanted, home.control)
    return behind(step).then(if (isKeptOn) Modifier.keepScreenOn() else Modifier)
}

/** Only while a session is at work: a map that nobody fills need not cost the battery (FDS-2.3). */
internal fun keepsScreenOn(
    platform: String,
    isWanted: Boolean,
    control: Control,
): Boolean = platform in phones && isWanted && control != Control.START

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

/** Of the help on nodes: one with GPS places its own points (FDS-1.7). */
private const val GPS_STEP = 5

internal val phones = setOf("android", "ios") // no text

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
