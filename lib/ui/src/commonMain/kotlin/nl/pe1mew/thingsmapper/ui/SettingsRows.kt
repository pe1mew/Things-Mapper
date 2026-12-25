// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.SettingKey

/** The name of what stands below it. */
@Composable
internal fun GroupTitle(text: String) =
    Text(
        text,
        Modifier.padding(top = 8.dp).semantics { heading() },
        LocalColours.current.onSurfaceVariant,
        style = MaterialTheme.typography.labelLarge,
    )

/** A line of explanation, or a warning. */
@Composable
internal fun Note(
    text: String,
    isWarning: Boolean = false,
) {
    val colours = LocalColours.current
    val colour = if (isWarning) colours.warnText else colours.onSurfaceVariant
    Text(text, color = colour, style = MaterialTheme.typography.bodyMedium)
}

/** Leads to a page, and says what is set there now. */
@Composable
internal fun PageRow(
    title: String,
    state: String?,
    icon: Symbol? = null,
    end: Symbol = Symbol.NEXT,
    onClick: () -> Unit,
) = Row(
    Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = LocalMeasures.current.target)
        .padding(vertical = 6.dp),
    Arrangement.spacedBy(16.dp),
    Alignment.CenterVertically,
) {
    val muted = LocalColours.current.onSurfaceVariant
    icon?.let { Icon(it.vector, null, tint = muted) }
    Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        state?.let { Text(it, color = muted, style = MaterialTheme.typography.bodyMedium) }
    }
    Icon(end.vector, null, tint = muted)
}

/** One of several, of which one is chosen; it cannot be changed with [onChoose] null. */
@Composable
internal fun RadioRow(
    title: String,
    isChosen: Boolean,
    help: String? = null,
    onChoose: (() -> Unit)?,
) = Row(
    Modifier
        .fillMaxWidth()
        .selectable(isChosen, onChoose != null, Role.RadioButton) { onChoose?.invoke() }
        .heightIn(min = LocalMeasures.current.target)
        .padding(vertical = 4.dp),
    Arrangement.spacedBy(12.dp),
    Alignment.CenterVertically,
) {
    RadioButton(isChosen, null, enabled = onChoose != null)
    Column {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        val muted = LocalColours.current.onSurfaceVariant
        help?.let { Text(it, color = muted, style = MaterialTheme.typography.bodyMedium) }
    }
}

/** A choice from a list that opens with a tap; the present one stands at the right. */
@Composable
internal fun <T> ChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    chosen: T,
    help: String? = null,
    onChoose: ((T) -> Unit)?,
) = BoxWithConstraints {
    // A long name of a port breaks into lines
    val widest = maxWidth * WIDEST_CHOICE
    var isOpen by remember { mutableStateOf(false) }
    val muted = LocalColours.current.onSurfaceVariant
    val open = Modifier.clickable(onChoose != null, role = Role.DropdownList) { isOpen = true }
    Row(
        Modifier
            .fillMaxWidth()
            .then(open)
            .heightIn(min = LocalMeasures.current.target)
            .padding(vertical = 6.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            help?.let { Text(it, color = muted, style = MaterialTheme.typography.bodyMedium) }
        }
        val name = options.find { it.first == chosen }?.second.orEmpty()
        val colour = if (onChoose == null) muted else LocalColours.current.primary
        val style = MaterialTheme.typography.labelLarge.copy(textAlign = TextAlign.End)
        Text(name, Modifier.widthIn(max = widest), colour, style = style)
        if (onChoose != null) Icon(Symbol.FOLD_OUT.vector, null, tint = muted)
    }
    DropdownMenu(isOpen, { isOpen = false }) {
        for ((option, name) in options) {
            DropdownMenuItem({ Text(name) }, onClick = {
                isOpen = false
                onChoose?.invoke(option)
            })
        }
    }
}

private const val WIDEST_CHOICE = 0.5f

/** A whole number from a few that make sense. One that is set and not among them, by a file, stands with them. */
@Composable
internal fun NumberRow(
    parts: SettingsParts,
    key: SettingKey<Int>,
    title: String,
    numbers: List<Pair<Int, Phrase>>,
    unit: (Int) -> Phrase,
    help: String? = null,
) {
    if (!parts.values.isShown(key)) return
    val chosen = parts.values[key]
    val all = if (numbers.any { it.first == chosen }) numbers else listOf(chosen to unit(chosen)) + numbers
    ChoiceRow(title, all.map { it.first to it.second.text() }, chosen, parts.help(key, help), parts.change(key))
}

/** A setting that is on or off. */
@Composable
internal fun FlagRow(
    parts: SettingsParts,
    key: SettingKey<Boolean>,
    title: String,
    help: String? = null,
) {
    if (!parts.values.isShown(key)) return
    SwitchRow(title, parts.help(key, help), parts.values[key], onChange = parts.change(key))
}
