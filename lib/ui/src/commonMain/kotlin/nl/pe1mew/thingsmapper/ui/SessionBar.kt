// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.open_map
import org.jetbrains.compose.resources.stringResource

/** Opens the map, where *Stop* is. The kiosk needs no [button] for that: *Back to the map* stands beside the bar. */
@Composable
internal fun SessionBar(
    line: SessionLine,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier,
    button: String? = stringResource(Res.string.open_map),
    style: TextStyle = MaterialTheme.typography.titleSmall,
) {
    val colours = LocalColours.current
    Row(
        modifier
            .fillMaxWidth()
            .background(colours.card)
            .clickable(role = Role.Button, onClick = onOpenMap)
            .heightIn(min = LocalMeasures.current.target)
            .padding(horizontal = 16.dp),
        Arrangement.spacedBy(8.dp),
        Alignment.CenterVertically,
    ) {
        ToneDot(line.tone)
        Text(line.text.text(), Modifier.weight(1f), style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        button?.let { Text(it, color = colours.primary, style = style, maxLines = 1) }
    }
}
