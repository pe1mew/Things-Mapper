// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.back_to_map
import nl.pe1mew.thingsmapper.ui.resources.screen_more
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A screen with the navigation and the session bar around it (04 GUI design, section 3). The [content] fills all that
 * is left, also behind the bars of the system and the camera; what can be read or tapped in it keeps to the padding
 * that it gets. [insets] are what the system covers.
 */
@Composable
internal fun AppFrame(
    state: FrameState,
    onOpen: (Screen) -> Unit,
    insets: WindowInsets,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    Box(modifier.fillMaxSize().background(LocalColours.current.surface)) {
        when (state.layout) {
            AppLayout.PHONE -> PhoneFrame(state, onOpen, insets, content)
            AppLayout.DESKTOP -> DesktopFrame(state, onOpen, insets, content)
            AppLayout.KIOSK -> KioskFrame(state, onOpen, content)
        }
    }
}

@Composable
private fun PhoneFrame(
    state: FrameState,
    onOpen: (Screen) -> Unit,
    insets: WindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    val colours = LocalColours.current
    val sides = insets.only(WindowInsetsSides.Horizontal)
    var below by remember { mutableIntStateOf(0) }
    Column {
        // The navigation has taken the room of the lower edge already
        val lower = insets.only(WindowInsetsSides.Bottom)
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .consumeWindowInsets(lower)
                .above(below),
        ) {
            content(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top).asPaddingValues())
        }
        Column(Modifier.background(colours.card).onSizeChanged { below = it.height }) {
            HorizontalDivider(color = colours.outline)
            state.bar?.let {
                SessionBar(it, { onOpen(Screen.MAP) }, Modifier.windowInsetsPadding(sides))
                HorizontalDivider(color = colours.outline)
            }
            val below = insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            Row(Modifier.windowInsetsPadding(below).fillMaxWidth().selectableGroup()) {
                for (screen in Screen.bar) {
                    // The screens that are not in the bar open from the settings
                    val here = state.screen.takeIf { it in Screen.bar } ?: Screen.SETTINGS
                    val (icon, title) = if (screen == Screen.SETTINGS) more else screen.icon to screen.title
                    NavigationItem(icon, title, screen == here, { onOpen(screen) }, Modifier.weight(1f))
                }
            }
        }
    }
}

/** A keyboard covers the [height] below the content first, and only what is left of it takes room of the content. */
private fun Modifier.above(height: Int): Modifier = consumeWindowInsets(WindowInsets(bottom = height))

@Composable
private fun DesktopFrame(
    state: FrameState,
    onOpen: (Screen) -> Unit,
    insets: WindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    val colours = LocalColours.current
    Row {
        val left = insets.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
        Column(
            Modifier
                .background(colours.card)
                .windowInsetsPadding(left)
                .width(RAIL)
                .fillMaxHeight()
                .selectableGroup(),
        ) {
            for (screen in Screen.rail) {
                if (screen == Screen.SETTINGS) Spacer(Modifier.weight(1f))
                val isHere = screen == (state.screen.takeIf { it in Screen.rail } ?: Screen.SETTINGS)
                val ground = if (isHere) colours.primary.copy(alpha = TINT) else Color.Transparent
                val place = Modifier.padding(8.dp).background(ground, RoundedCornerShape(12.dp))
                NavigationItem(screen.icon, screen.title, isHere, { onOpen(screen) }, place)
            }
        }
        VerticalDivider(color = colours.outline)
        Column {
            var barHeight by remember { mutableIntStateOf(0) }
            Box(Modifier.weight(1f).fillMaxWidth().above(if (state.bar == null) 0 else barHeight)) {
                val sides = if (state.bar == null) WindowInsetsSides.Vertical else WindowInsetsSides.Top
                content(insets.only(WindowInsetsSides.End + sides).asPaddingValues())
            }
            state.bar?.let {
                HorizontalDivider(color = colours.outline)
                val below = insets.only(WindowInsetsSides.End + WindowInsetsSides.Bottom)
                SessionBar(
                    it,
                    { onOpen(Screen.MAP) },
                    Modifier
                        .onSizeChanged { size ->
                            barHeight = size.height
                        }.background(colours.card)
                        .windowInsetsPadding(below),
                )
            }
        }
    }
}

/** The map has the whole display; every other screen is a sheet over it with the way back at the top. */
@Composable
private fun KioskFrame(
    state: FrameState,
    onOpen: (Screen) -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    if (state.screen == Screen.MAP) {
        content(PaddingValues(0.dp))
        return
    }
    val colours = LocalColours.current
    val target = LocalMeasures.current.target
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            Arrangement.spacedBy(16.dp),
            Alignment.CenterVertically,
        ) {
            val look = ButtonDefaults.outlinedButtonColors(colours.card, colours.primary)
            val line = BorderStroke(1.5.dp, colours.primary)
            OutlinedButton({ onOpen(Screen.MAP) }, Modifier.height(target), colors = look, border = line) {
                Text(stringResource(Res.string.back_to_map), style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
            val style = MaterialTheme.typography.headlineSmall
            Text(stringResource(state.screen.title), Modifier.weight(1f), style = style, maxLines = 1, overflow = cut)
            state.bar?.let {
                val shape = RoundedCornerShape(12.dp)
                val place = Modifier.weight(1f).clip(shape).border(1.dp, colours.outline, shape)
                SessionBar(it, { onOpen(Screen.MAP) }, place, null, MaterialTheme.typography.labelLarge)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { content(PaddingValues(0.dp)) }
    }
}

@Composable
private fun NavigationItem(
    icon: Symbol,
    title: StringResource,
    isHere: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = LocalColours.current
    val colour = if (isHere) colours.primary else colours.onSurfaceVariant
    Column(
        modifier
            .fillMaxWidth()
            .selectable(isHere, role = Role.Tab, onClick = onClick)
            .heightIn(min = ITEM)
            .padding(vertical = 6.dp),
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        Icon(icon.vector, null, tint = colour)
        val style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold.takeIf { isHere })
        Text(stringResource(title), color = colour, style = style, maxLines = 1, overflow = cut)
    }
}

/** On a phone the settings also lead to the other screens. */
private val more = Symbol.MORE to Res.string.screen_more
private val cut = TextOverflow.Ellipsis
private val RAIL = 88.dp
private val ITEM = 56.dp
private const val TINT = 0.12f
