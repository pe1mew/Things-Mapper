// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.done
import nl.pe1mew.thingsmapper.ui.resources.help_1
import nl.pe1mew.thingsmapper.ui.resources.help_2
import nl.pe1mew.thingsmapper.ui.resources.help_3
import nl.pe1mew.thingsmapper.ui.resources.help_4
import nl.pe1mew.thingsmapper.ui.resources.help_5
import nl.pe1mew.thingsmapper.ui.resources.help_6
import nl.pe1mew.thingsmapper.ui.resources.help_title
import nl.pe1mew.thingsmapper.ui.resources.mode_computer
import nl.pe1mew.thingsmapper.ui.resources.mode_node
import nl.pe1mew.thingsmapper.ui.resources.mode_phone
import nl.pe1mew.thingsmapper.ui.resources.position_app_when
import nl.pe1mew.thingsmapper.ui.resources.position_by_app
import nl.pe1mew.thingsmapper.ui.resources.position_computer
import nl.pe1mew.thingsmapper.ui.resources.position_own
import nl.pe1mew.thingsmapper.ui.resources.position_own_when_computer
import nl.pe1mew.thingsmapper.ui.resources.position_own_when_phone
import nl.pe1mew.thingsmapper.ui.resources.position_phone
import nl.pe1mew.thingsmapper.ui.resources.position_question
import nl.pe1mew.thingsmapper.ui.resources.position_satellites
import nl.pe1mew.thingsmapper.ui.resources.position_what_to_send
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Whether the application runs on a phone, whose position is then the one that a node without GPS takes. */
internal val LocalIsPhone = staticCompositionLocalOf { false }

/** Whose position the points of a node take; a tap changes it (FDS-4.6). */
@Composable
internal fun ModeLine(
    mode: NodeMode?,
    satellites: Int?,
    onClick: () -> Unit,
) {
    Link(modeWords(mode, satellites).text(), onClick = onClick)
}

@Composable
internal fun modeWords(
    mode: NodeMode?,
    satellites: Int?,
): Phrase =
    when (NodeMode.effective(mode)) {
        PositionMode.APP -> {
            phrase(if (LocalIsPhone.current) Res.string.mode_phone else Res.string.mode_computer)
        }

        PositionMode.NODE -> {
            val sky = satellites?.let { phrase(Res.string.position_satellites, phrase(it)) }
            joined(listOfNotNull(phrase(Res.string.mode_node), sky))
        }
    }

/** The two choices, each with when it fits. [last] is what the last message of the [node] held, if it is known. */
@Composable
internal fun PositionSheet(
    node: String,
    mode: NodeMode?,
    last: NodePosition?,
    onChoose: (PositionMode) -> Unit,
    onClose: () -> Unit,
) {
    var showsHelp by remember { mutableStateOf(false) }
    if (showsHelp) {
        HelpSheet { showsHelp = false }
        return
    }
    val isPhone = LocalIsPhone.current
    val muted = LocalColours.current.onSurfaceVariant
    val small = MaterialTheme.typography.bodyMedium
    val now = NodeMode.effective(mode)
    Sheet(stringResource(Res.string.position_question, node), onClose) {
        Column(Modifier.selectableGroup(), Arrangement.spacedBy(12.dp)) {
            val app = if (isPhone) Res.string.position_phone else Res.string.position_computer
            ModeChoice(app, Res.string.position_app_when, now == PositionMode.APP, { onChoose(PositionMode.APP) })
            val own = if (isPhone) Res.string.position_own_when_phone else Res.string.position_own_when_computer
            ModeChoice(Res.string.position_own, own, now == PositionMode.NODE, { onChoose(PositionMode.NODE) }) {
                last?.let { Text(it.words.text(), color = muted, style = small) }
                Link(stringResource(Res.string.position_what_to_send)) { showsHelp = true }
            }
        }
        if (mode?.setByUser == false) Text(stringResource(Res.string.position_by_app), color = muted, style = small)
        Row { PageButton(stringResource(Res.string.done), isMain = true, onClick = onClose) }
    }
}

@Composable
private fun ModeChoice(
    name: StringResource,
    fits: StringResource,
    isChosen: Boolean,
    onClick: () -> Unit,
    more: @Composable () -> Unit = {},
) = Card(isChosen = isChosen) {
    Row(Modifier.selectable(isChosen, role = Role.RadioButton, onClick = onClick).padding(12.dp)) {
        RadioButton(isChosen, null)
        Column(Modifier.weight(1f).padding(start = 12.dp), Arrangement.spacedBy(4.dp)) {
            Text(stringResource(name), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(fits), style = MaterialTheme.typography.bodyMedium)
            more()
        }
    }
}

/** *Setting up an application for mapping* (FDS-1.7). */
@Composable
internal fun HelpSheet(
    /** The one that matters now, from 1 on. */
    step: Int? = null,
    onClose: () -> Unit,
) = Sheet(stringResource(Res.string.help_title), onClose) {
    val points = Res.string.run { listOf(help_1, help_2, help_3, help_4, help_5, help_6) }
    for ((index, point) in points.withIndex()) {
        val requester = remember { BringIntoViewRequester() }
        if (index + 1 == step) LaunchedEffect(Unit) { requester.bringIntoView() }
        Row(Modifier.bringIntoViewRequester(requester), Arrangement.spacedBy(12.dp)) {
            Text("${index + 1}", style = MaterialTheme.typography.titleSmall)
            Text(stringResource(point), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
