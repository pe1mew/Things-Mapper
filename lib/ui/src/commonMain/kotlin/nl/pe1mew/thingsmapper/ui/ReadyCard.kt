// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.close
import nl.pe1mew.thingsmapper.ui.resources.ready_screen
import nl.pe1mew.thingsmapper.ui.resources.ready_start
import nl.pe1mew.thingsmapper.ui.resources.ready_take_many
import nl.pe1mew.thingsmapper.ui.resources.ready_take_one
import nl.pe1mew.thingsmapper.ui.resources.ready_title
import org.jetbrains.compose.resources.stringResource

/** After the steps of the first start: what to do now (04 GUI design, section 6). */
@Composable
internal fun ReadyCard(
    profile: Profile,
    onClose: () -> Unit,
) {
    val colours = LocalColours.current
    val shape = RoundedCornerShape(12.dp)
    val travels = profile.deviceIds.filter { NodeMode.effective(profile.modeOf(it)) == PositionMode.APP }
    val lines =
        listOfNotNull(
            // One that sends its own position may be anywhere
            when (travels.size) {
                0 -> phrase(Res.string.ready_start)
                1 -> phrase(Res.string.ready_take_one, Phrase.Verbatim(travels.single()))
                else -> phrase(Res.string.ready_take_many)
            },
            phrase(Res.string.ready_screen).takeIf { LocalIsPhone.current },
        )
    Row(Modifier.fillMaxWidth().background(colours.card, shape).border(1.dp, colours.outline, shape)) {
        Column(Modifier.weight(1f).padding(16.dp), Arrangement.spacedBy(4.dp)) {
            Text(stringResource(Res.string.ready_title), style = MaterialTheme.typography.titleSmall)
            for (line in lines) Text(line.text(), style = MaterialTheme.typography.bodyMedium)
        }
        IconButton(onClose, Modifier.size(LocalMeasures.current.target)) {
            Icon(Symbol.CLOSE.vector, stringResource(Res.string.close), tint = colours.onSurfaceVariant)
        }
    }
}
