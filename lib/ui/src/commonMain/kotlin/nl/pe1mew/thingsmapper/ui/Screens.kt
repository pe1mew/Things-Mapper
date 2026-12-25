// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.screen_about
import nl.pe1mew.thingsmapper.ui.resources.screen_diagnostics
import nl.pe1mew.thingsmapper.ui.resources.screen_drive
import nl.pe1mew.thingsmapper.ui.resources.screen_map
import nl.pe1mew.thingsmapper.ui.resources.screen_profiles
import nl.pe1mew.thingsmapper.ui.resources.screen_sessions
import nl.pe1mew.thingsmapper.ui.resources.screen_settings
import nl.pe1mew.thingsmapper.ui.resources.screen_statistics
import org.jetbrains.compose.resources.StringResource

/** The screens that the navigation leads to (04 GUI design, section 3); others open from them. */
internal enum class Screen(
    val route: String,
    val title: StringResource,
    val icon: Symbol,
    /** Has *Start* and *Stop*, and so no session bar. */
    val hasPrimaryControl: Boolean = false,
) {
    MAP("map", Res.string.screen_map, Symbol.MAP, hasPrimaryControl = true),
    DRIVE("drive", Res.string.screen_drive, Symbol.DRIVE, hasPrimaryControl = true),
    SESSIONS("sessions", Res.string.screen_sessions, Symbol.SESSIONS),
    PROFILES("profiles", Res.string.screen_profiles, Symbol.PROFILES),
    STATISTICS("statistics", Res.string.screen_statistics, Symbol.STATISTICS),
    DIAGNOSTICS("diagnostics", Res.string.screen_diagnostics, Symbol.DIAGNOSTICS),
    SETTINGS("settings", Res.string.screen_settings, Symbol.SETTINGS),

    /** Opens from the settings only. */
    ABOUT("about", Res.string.screen_about, Symbol.ABOUT),
    ;

    companion object {
        /** Below the phone's screen; what is missing there opens from the settings, which are called *More*. */
        val bar = listOf(MAP, DRIVE, SESSIONS, SETTINGS)

        /** Beside the desktop's; the settings stand apart from the others. */
        val rail = listOf(MAP, SESSIONS, PROFILES, STATISTICS, DIAGNOSTICS, SETTINGS)
    }
}

/** How the screens are arranged (REQ-P-006). */
internal enum class AppLayout {
    /** Navigation below. */
    PHONE,

    /** Navigation at the left, and a panel at the right of the map. */
    DESKTOP,

    /** No navigation: a gear on the map opens the settings. */
    KIOSK,
    ;

    companion object {
        /** From this size on the map keeps enough room beside the navigation and the panel. */
        private val WIDE = 840.dp
        private val HIGH = 480.dp

        fun of(
            width: Dp,
            height: Dp,
            isKiosk: Boolean,
        ): AppLayout =
            when {
                isKiosk -> KIOSK
                width >= WIDE && height >= HIGH -> DESKTOP
                else -> PHONE
            }
    }
}

/** What stands around every screen. */
@Immutable
internal data class FrameState(
    val layout: AppLayout,
    val screen: Screen,
    /** Null without a session. */
    val session: SessionLine? = null,
) {
    val bar: SessionLine? get() = session.takeIf { !screen.hasPrimaryControl }
}

/** What a screen gets from the frame around it. */
@Immutable
internal class ScreenPlace(
    val layout: AppLayout,
    /** Covered by the system: what can be read or tapped keeps clear of it. */
    val room: PaddingValues,
    val onOpen: (Screen) -> Unit,
)
