// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.session_stopping
import nl.pe1mew.thingsmapper.ui.resources.start
import nl.pe1mew.thingsmapper.ui.resources.stop
import org.jetbrains.compose.resources.stringResource

/** The drive view as far as it is built: the indicators, a banner and the primary control. */
@Composable
internal fun DriveScreen(
    state: HomeState,
    on: (HomeEvent) -> Unit,
    room: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val bar = LocalMeasures.current.bar
    Box(modifier.fillMaxSize().background(LocalColours.current.surface)) {
        Column(
            Modifier
                .padding(room)
                .padding(top = bar)
                .padding(MARGIN)
                .fillMaxSize(),
        ) {
            // Whether the map shows points matters on the map only
            val banners = state.banners.without(BannerKey(BannerKind.POINTS_HIDDEN))
            BannerHost(banners, { on(HomeEvent.Close(it)) }, Modifier.widthIn(max = WIDEST))
            Box(Modifier.weight(1f).align(Alignment.CenterHorizontally), Alignment.Center) {
                state.missing?.let { NoticeCard(it.phrase()) }
            }
            WidePrimaryControl(state.control, on, Modifier.align(Alignment.CenterHorizontally))
        }
        IndicatorBar(state.indicators, {}, room = room)
    }
}

private val MARGIN = 12.dp

/** A banner over a whole desktop could not be read at a glance. */
private val WIDEST = 560.dp
