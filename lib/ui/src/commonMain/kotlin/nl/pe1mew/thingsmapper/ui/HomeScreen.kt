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

/** What stands on the map and in the drive view: the indicators, a banner and the primary control. */
@Composable
internal fun HomeScreen(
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
            BannerHost(state.banners, { on(HomeEvent.Close(it)) }, Modifier.widthIn(max = WIDEST))
            Box(Modifier.weight(1f).align(Alignment.CenterHorizontally), Alignment.Center) {
                state.missing?.let { Card(it.phrase()) }
            }
            PrimaryControl(state.control, on, Modifier.align(Alignment.CenterHorizontally))
        }
        IndicatorBar(state.indicators, {}, room = room)
    }
}

@Composable
private fun Card(phrase: Phrase) {
    val colours = LocalColours.current
    val shape = RoundedCornerShape(12.dp)
    val place = Modifier.background(colours.card, shape).border(1.dp, colours.outline, shape).padding(MARGIN)
    Text(phrase.text(), place, style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun PrimaryControl(
    control: Control,
    on: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = LocalColours.current
    val (ground, letters) =
        if (control == Control.START) colours.primary to colours.onPrimary else colours.stop to colours.onStop
    val word =
        when (control) {
            Control.START -> Res.string.start
            Control.STOP -> Res.string.stop
            Control.BUSY -> Res.string.session_stopping
        }
    Button(
        { on(if (control == Control.START) HomeEvent.Start else HomeEvent.Stop) },
        modifier.heightIn(min = HIGH).widthIn(min = WIDE),
        enabled = control != Control.BUSY,
        colors = ButtonDefaults.buttonColors(ground, letters),
    ) {
        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            if (control != Control.BUSY) {
                val symbol = if (control == Control.START) Symbol.START else Symbol.STOP
                Icon(symbol.vector, null, Modifier.size(LocalMeasures.current.icon))
            }
            Text(stringResource(word), style = MaterialTheme.typography.titleSmall)
        }
    }
}

private val MARGIN = 12.dp

/** A banner over a whole desktop could not be read at a glance. */
private val WIDEST = 560.dp
private val HIGH = 72.dp
private val WIDE = 160.dp
