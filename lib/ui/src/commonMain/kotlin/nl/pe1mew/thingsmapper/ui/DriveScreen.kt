// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/** What matters while driving, in letters that can be read at a glance (FDS-9.3; 04 GUI design, SCR-03). */
@Composable
internal fun DriveScreen(
    state: HomeState,
    on: (HomeEvent) -> Unit,
    room: PaddingValues,
    modifier: Modifier = Modifier,
    /** For the summary after *Stop*. */
    figures: SessionFigures = SessionFigures(),
) {
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(LocalColours.current.surface)
            .padding(room)
            .padding(MARGIN),
    ) {
        val isUpright = maxHeight > maxWidth
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(GAP)) {
            val link = state.indicators.find { it.kind == IndicatorKind.LINK }
            val position = state.indicators.find { it.kind == IndicatorKind.POSITION }
            val rest = Modifier.weight(1f).fillMaxWidth()
            if (isUpright) {
                link?.let { DriveBar(it, Modifier.fillMaxWidth()) }
                position?.let { DriveBar(it, Modifier.fillMaxWidth()) }
                Figures(state, on, isUpright, rest, figures)
                SessionAndUpload(state, Modifier.fillMaxWidth())
                LargePrimaryControl(state.control, on, Modifier.fillMaxWidth().height(CONTROL))
            } else {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(GAP)) {
                    link?.let { DriveBar(it, Modifier.weight(1f)) }
                    position?.let { DriveBar(it, Modifier.weight(1f)) }
                }
                Row(rest, Arrangement.spacedBy(MARGIN)) {
                    Figures(state, on, isUpright, Modifier.weight(1f).fillMaxHeight(), figures)
                    Column(Modifier.width(SIDE).fillMaxHeight(), Arrangement.spacedBy(GAP)) {
                        RunningBar(state, Modifier.fillMaxWidth())
                        UploadBar(state, Modifier.fillMaxWidth())
                        LargePrimaryControl(state.control, on, Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
        }
    }
}

/** The numbers, and over the lower ones what the user has to know first. */
@Composable
private fun Figures(
    state: HomeState,
    on: (HomeEvent) -> Unit,
    isUpright: Boolean,
    modifier: Modifier,
    figures: SessionFigures,
) = Box(modifier) {
    LimitedLetters { DriveFigures(state.live, isUpright, Modifier.fillMaxSize()) }
    Column(Modifier.align(Alignment.BottomCenter), Arrangement.spacedBy(GAP), Alignment.CenterHorizontally) {
        state.missing?.let { NoticeCard(it.phrase()) }
        val place = Modifier.weight(1f, fill = false).widthIn(max = WIDEST)
        BannerHost(state.banners.atTheWheel(), on, place)
        state.ended?.let { EndedCard(it, figures, on, place) }
    }
}

/**
 * These letters are nearly twice as large as those of the other screens already. In twice that size again, which a
 * phone can be set to, the bars would leave no room for the numbers.
 */
@Composable
internal fun LimitedLetters(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val limited = Density(density.density, density.fontScale.coerceAtMost(MOST_ENLARGED))
    CompositionLocalProvider(LocalDensity provides limited, content = content)
}

private const val MOST_ENLARGED = 1.3f
private val MARGIN = 12.dp
private val GAP = 6.dp
private val CONTROL = 96.dp
private val SIDE = 240.dp

/** A banner over a whole desktop could not be read at a glance. */
private val WIDEST = 560.dp
