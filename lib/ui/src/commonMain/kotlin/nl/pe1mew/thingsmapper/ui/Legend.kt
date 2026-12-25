// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.legend_above
import nl.pe1mew.thingsmapper.ui.resources.legend_fold
import nl.pe1mew.thingsmapper.ui.resources.legend_rest
import org.jetbrains.compose.resources.stringResource

/** What the colours of the points and lines mean (REQ-F-066). A tap folds it to the colours alone, and back. */
@Composable
internal fun Legend(
    modifier: Modifier = Modifier,
    isInOneRow: Boolean = false,
    isFoldedAtFirst: Boolean = false,
) {
    var isFolded by rememberSaveable { mutableStateOf(isFoldedAtFirst) }
    val colours = LocalColours.current
    val shape = RoundedCornerShape(8.dp)
    val action = stringResource(Res.string.legend_fold)
    val look =
        modifier
            .clip(shape)
            .background(colours.card.copy(alpha = OPACITY))
            .border(1.dp, colours.outline, shape)
            .clickable(onClickLabel = action, role = Role.Button) { isFolded = !isFolded }
            .padding(horizontal = 7.dp, vertical = 8.dp)
    if (isInOneRow) {
        FlowRow(look, Arrangement.spacedBy(12.dp), Arrangement.spacedBy(2.dp)) { Classes(isFolded) }
    } else {
        Column(look, Arrangement.spacedBy(if (isFolded) 2.dp else 0.dp)) { Classes(isFolded) }
    }
}

@Composable
private fun Classes(isFolded: Boolean) {
    for (level in LevelClass.entries) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Swatch(level)
            if (!isFolded) {
                val style = MaterialTheme.typography.labelMedium
                ShrinkingText(level.words().text(), style)
            }
        }
    }
}

/** The colour of a level, with an outline because some of them are hard to see. */
@Composable
internal fun Swatch(
    level: LevelClass,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(2.dp)
    Box(modifier.size(12.dp, 10.dp).background(level.colour, shape).border(1.dp, LocalColours.current.onSurface, shape))
}

/** Such as "> −100 dBm"; only the first one has the unit. */
internal fun LevelClass.words(): Phrase =
    when (this) {
        LevelClass.UNKNOWN -> phrase(Res.string.legend_rest, whole(LevelClass.BLUE.above))
        LevelClass.entries.first() -> phrase(Res.string.legend_above, dbm(above))
        else -> phrase(Res.string.legend_above, whole(above))
    }

private const val OPACITY = 0.94f
