// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.back
import nl.pe1mew.thingsmapper.ui.resources.cancel
import nl.pe1mew.thingsmapper.ui.resources.close
import org.jetbrains.compose.resources.stringResource

/**
 * A screen with a [title], [content] that scrolls and a [foot], mostly with [PageButtons], that stays in reach
 * below it. A line of text across a whole desktop could not be read, so that the content keeps to a column.
 */
@Composable
internal fun Page(
    title: String?,
    room: PaddingValues,
    onBack: (() -> Unit)? = null,
    foot: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) = Column(
    Modifier
        .fillMaxSize()
        .padding(room)
        .consumeWindowInsets(room)
        .imePadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    title?.let { PageHead(it, onBack) }
    Column(
        Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .widthIn(max = WIDEST)
            .fillMaxWidth()
            .padding(horizontal = SIDE, vertical = GAP),
        Arrangement.spacedBy(GAP),
        content = content,
    )
    if (foot == null) return@Column
    HorizontalDivider(color = LocalColours.current.outline)
    Box(Modifier.fillMaxWidth().background(LocalColours.current.card), Alignment.Center) {
        val place = Modifier.widthIn(max = WIDEST).fillMaxWidth().padding(horizontal = SIDE, vertical = GAP)
        Column(place, Arrangement.spacedBy(8.dp), content = foot)
    }
}

@Composable
private fun PageHead(
    title: String,
    onBack: (() -> Unit)?,
) = Row(
    Modifier
        .widthIn(max = WIDEST)
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    onBack?.let {
        IconButton(it, Modifier.size(LocalMeasures.current.target)) {
            Icon(Symbol.BACK.vector, stringResource(Res.string.back))
        }
    }
    val style = MaterialTheme.typography.titleLarge
    val place = Modifier.padding(horizontal = 12.dp).semantics { heading() }
    Text(title, place, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun PageButtons(content: @Composable RowScope.() -> Unit) =
    Row(horizontalArrangement = Arrangement.spacedBy(GAP), content = content)

/** The user has made the letters so large that what fits beside each other otherwise does not. */
@Composable
internal fun isLargePrint(): Boolean = LocalDensity.current.fontScale > LARGE

/** One of the buttons at the foot of a page; they share the width. */
@Composable
internal fun RowScope.PageButton(
    text: String,
    isMain: Boolean,
    isEnabled: Boolean = true,
    onClick: () -> Unit,
) {
    val share = if (isLargePrint()) text.length.coerceAtLeast(SHORT).toFloat() else 1f
    val place = Modifier.weight(share).heightIn(min = LocalMeasures.current.target)
    val words: @Composable RowScope.() -> Unit = { ShrinkingText(text, MaterialTheme.typography.labelLarge) }
    // Large letters need the room
    val sides = PaddingValues(horizontal = 12.dp)
    if (isMain) {
        Button(onClick, place, isEnabled, contentPadding = sides, content = words)
    } else {
        OutlinedButton(onClick, place, isEnabled, contentPadding = sides, content = words)
    }
}

/** What stands together, in a frame. */
@Composable
internal fun Card(
    modifier: Modifier = Modifier,
    isChosen: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colours = LocalColours.current
    val shape = RoundedCornerShape(12.dp)
    val (line, colour) = if (isChosen) 2.dp to colours.primary else 1.dp to colours.outline
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colours.card)
            .border(line, colour, shape),
        content = content,
    )
}

/** Words that can be tapped, as high as a finger needs. */
@Composable
internal fun Link(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) = Box(
    modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = LocalMeasures.current.target),
    Alignment.CenterStart,
) {
    Text(text, color = LocalColours.current.primary, style = MaterialTheme.typography.labelLarge)
}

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

private const val LARGE = 1.3f
private const val SHORT = 8
private val SIDE = 16.dp
private val GAP = 12.dp
private val WIDEST = 640.dp
private val WIDEST_SHEET = 560.dp
private val NARROW = 600.dp
