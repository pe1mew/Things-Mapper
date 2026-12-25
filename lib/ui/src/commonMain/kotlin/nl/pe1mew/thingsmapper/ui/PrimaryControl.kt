// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.session_stopping
import nl.pe1mew.thingsmapper.ui.resources.start
import nl.pe1mew.thingsmapper.ui.resources.start_mapping
import nl.pe1mew.thingsmapper.ui.resources.stop
import nl.pe1mew.thingsmapper.ui.resources.stop_mapping
import org.jetbrains.compose.resources.stringResource

/** *Start* and *Stop* as a round control on the map of a phone, where only its icon has room. */
@Composable
internal fun RoundPrimaryControl(
    control: Control,
    on: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = stringResource(control.word)
    val look = modifier.size(HIGH).semantics { contentDescription = name }
    Button(
        { on(control.event) },
        look,
        enabled = control != Control.BUSY,
        shape = CircleShape,
        colors = control.colours(),
        contentPadding = PaddingValues(0.dp),
    ) { ControlIcon(control, ICON) }
}

/** *Start* and *Stop* that can be found without looking for it, for the drive view. */
@Composable
internal fun LargePrimaryControl(
    control: Control,
    on: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MaterialTheme.typography.headlineSmall
    Button({ on(control.event) }, modifier, enabled = control != Control.BUSY, colors = control.colours()) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            ControlIcon(control, ICON)
            ShrinkingText(stringResource(control.word), style)
        }
    }
}

/** *Start mapping* and *Stop mapping* in words, for a panel. */
@Composable
internal fun WidePrimaryControl(
    control: Control,
    on: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = HIGH,
    isShort: Boolean = false,
) {
    val word =
        when (control) {
            Control.START -> if (isShort) Res.string.start else Res.string.start_mapping
            Control.STOP -> if (isShort) Res.string.stop else Res.string.stop_mapping
            Control.BUSY -> Res.string.session_stopping
        }
    Button(
        { on(control.event) },
        modifier.heightIn(min = height).widthIn(min = WIDE),
        enabled = control != Control.BUSY,
        colors = control.colours(),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ControlIcon(control, LocalMeasures.current.icon)
            val style = MaterialTheme.typography.titleMedium
            Text(stringResource(word), style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ControlIcon(
    control: Control,
    size: Dp,
) {
    if (control == Control.BUSY) {
        CircularProgressIndicator(Modifier.size(size), LocalContentColor.current, strokeWidth = 3.dp)
    } else {
        val symbol = if (control == Control.START) Symbol.START else Symbol.STOP
        Icon(symbol.vector, null, Modifier.size(size))
    }
}

private val Control.word
    get() =
        when (this) {
            Control.START -> Res.string.start
            Control.STOP -> Res.string.stop
            Control.BUSY -> Res.string.session_stopping
        }

private val Control.event get() = if (this == Control.START) HomeEvent.Start else HomeEvent.Stop

@Composable
private fun Control.colours() =
    with(LocalColours.current) {
        val isStart = this@colours == Control.START
        ButtonDefaults.buttonColors(
            containerColor = if (isStart) primary else stop,
            contentColor = if (isStart) onPrimary else onStop,
            // While it stops the map lies behind it, so nothing of it may be transparent
            disabledContainerColor = card,
            disabledContentColor = onSurfaceVariant,
        )
    }

private val HIGH = 72.dp
private val WIDE = 160.dp
private val ICON = 32.dp
