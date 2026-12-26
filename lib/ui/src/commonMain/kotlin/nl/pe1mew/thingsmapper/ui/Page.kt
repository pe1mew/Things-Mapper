// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.back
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
) = PageFrame(title, room, onBack, foot) {
    Column(
        it
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SIDE, vertical = GAP),
        Arrangement.spacedBy(GAP),
        content = content,
    )
}

/** As [Page], for so much [content] that only what is in sight is made. */
@Composable
internal fun LongPage(
    title: String?,
    room: PaddingValues,
    onBack: (() -> Unit)? = null,
    foot: (@Composable ColumnScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) = PageFrame(title, room, onBack, foot) {
    LazyColumn(
        it.padding(horizontal = SIDE),
        contentPadding = PaddingValues(vertical = GAP),
        verticalArrangement = Arrangement.spacedBy(GAP),
        content = content,
    )
}

@Composable
internal fun PageFrame(
    title: String?,
    room: PaddingValues,
    onBack: (() -> Unit)?,
    foot: (@Composable ColumnScope.() -> Unit)?,
    content: @Composable (Modifier) -> Unit,
) = Column(
    Modifier
        .fillMaxSize()
        .padding(room)
        .consumeWindowInsets(room)
        .imePadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    title?.let { PageHead(it, onBack) }
    content(Modifier.weight(1f).widthIn(max = WIDEST).fillMaxWidth())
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

private const val LARGE = 1.3f
private const val SHORT = 8
private val SIDE = 16.dp
private val GAP = 12.dp
private val WIDEST = 640.dp
