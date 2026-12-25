// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.cancel
import nl.pe1mew.thingsmapper.ui.resources.close
import org.jetbrains.compose.resources.stringResource

/** Asks before something that cannot be undone; [action] names it, never *Yes* (04 GUI design, SCR-13). */
@Composable
internal fun Question(
    title: String,
    action: String,
    onCancel: () -> Unit,
    text: String? = null,
    cancel: String = stringResource(Res.string.cancel),
    onConfirm: () -> Unit,
) = AlertDialog(
    onDismissRequest = onCancel,
    title = { Text(title) },
    text = text?.let { { Text(it) } },
    confirmButton = { TextButton(onConfirm) { Text(action) } },
    dismissButton = { TextButton(onCancel) { Text(cancel) } },
)

/** At the lower edge of a phone, and in the middle of a wider display. The [foot] stays in reach below the rest. */
@Composable
internal fun Sheet(
    title: String,
    onClose: () -> Unit,
    foot: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) = Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        val isBelow = maxWidth < NARROW
        // The window of the dialog is as large as the display, so that nothing lies outside it
        Box(Modifier.fillMaxSize().pointerInput(onClose) { detectTapGestures { onClose() } })
        val top = 18.dp
        val below = if (isBelow) 0.dp else top
        Column(
            Modifier
                .align(if (isBelow) Alignment.BottomCenter else Alignment.Center)
                .widthIn(max = WIDEST_SHEET)
                .fillMaxWidth()
                .clip(RoundedCornerShape(top, top, below, below))
                .background(LocalColours.current.surface)
                // A tap beside the text does not close it
                .pointerInput(Unit) { detectTapGestures {} }
                .padding(start = SIDE, end = SIDE, bottom = SIDE),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val place = Modifier.weight(1f).padding(vertical = GAP).semantics { heading() }
                Text(title, place, style = MaterialTheme.typography.titleLarge)
                IconButton(onClose, Modifier.size(LocalMeasures.current.target)) {
                    Icon(Symbol.CLOSE.vector, stringResource(Res.string.close))
                }
            }
            val scroll = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
            Column(scroll, Arrangement.spacedBy(GAP), content = content)
            foot?.let { Column(Modifier.padding(top = GAP), Arrangement.spacedBy(GAP), content = it) }
        }
    }
}

/** To tick, with what it means below it. */
@Composable
internal fun CheckRow(
    title: String,
    help: String,
    isOn: Boolean,
    isWarning: Boolean = false,
    onChange: (Boolean) -> Unit,
) = Row(
    Modifier
        .fillMaxWidth()
        .toggleable(isOn, role = Role.Checkbox, onValueChange = onChange)
        .heightIn(min = LocalMeasures.current.target),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically,
) {
    Checkbox(isOn, null)
    Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Note(help, isWarning)
    }
}

private val SIDE = 16.dp
private val GAP = 12.dp
private val WIDEST_SHEET = 560.dp
private val NARROW = 600.dp
