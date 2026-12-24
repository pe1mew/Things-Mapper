// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Sizes that the kiosk, which is used at arm's length in a moving car, has larger (04 GUI design, section 2.3). */
internal enum class Measures(
    /** The least height and width of what can be touched. */
    val target: Dp,
    /** The height of the bar with the indicators. */
    val bar: Dp,
    val icon: Dp,
    val dot: Dp,
    val letters: Letters,
) {
    USUAL(
        target = 48.dp,
        bar = 40.dp,
        icon = 20.dp,
        dot = 9.dp,
        Letters(headline = 28, title = 20, body = 16, small = 14, label = 12),
    ),
    KIOSK(
        target = 64.dp,
        bar = 48.dp,
        icon = 28.dp,
        dot = 13.dp,
        Letters(headline = 34, title = 28, body = 24, small = 22, label = 22),
    ),
}

/** The sizes of the letters in sp (04 GUI design, section 2.2). */
internal data class Letters(
    val headline: Int,
    val title: Int,
    val body: Int,
    val small: Int,
    val label: Int,
)

internal val LocalMeasures = staticCompositionLocalOf { Measures.USUAL }
