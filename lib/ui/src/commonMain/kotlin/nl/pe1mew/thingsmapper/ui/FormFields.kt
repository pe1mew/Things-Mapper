// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.add
import nl.pe1mew.thingsmapper.ui.resources.add_node
import nl.pe1mew.thingsmapper.ui.resources.all_nodes
import nl.pe1mew.thingsmapper.ui.resources.all_nodes_help
import nl.pe1mew.thingsmapper.ui.resources.cancel
import nl.pe1mew.thingsmapper.ui.resources.field_nodes
import nl.pe1mew.thingsmapper.ui.resources.node_eui
import nl.pe1mew.thingsmapper.ui.resources.node_id
import nl.pe1mew.thingsmapper.ui.resources.remove_node
import nl.pe1mew.thingsmapper.ui.resources.tls_question
import nl.pe1mew.thingsmapper.ui.resources.tls_question_text
import nl.pe1mew.thingsmapper.ui.resources.tls_switch_off
import org.jetbrains.compose.resources.stringResource

/** A text that is a name for a computer: nothing corrects it. */
private val plainKeyboard = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false)

/** A field of the form, with what is wrong with it once the user has left it. */
@Composable
internal fun RuledField(
    form: ProfileForm,
    field: ProfileField,
    modifier: Modifier = Modifier,
    help: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    var hasFocus by remember { mutableStateOf(false) }
    val problem = form.problems[field]?.text?.takeUnless { hasFocus }
    PlainField(
        form.texts.getValue(field),
        stringResource(field.label(form.spec.type)),
        modifier.onFocusChanged { hasFocus = it.hasFocus },
        FieldLook(
            problem?.let { stringResource(it) } ?: help,
            problem != null,
            if (field == ProfileField.PORT) plainKeyboard.copy(keyboardType = KeyboardType.Number) else plainKeyboard,
        ),
        trailing,
    )
}

internal class FieldLook(
    val help: String? = null,
    val isWrong: Boolean = false,
    val keyboard: KeyboardOptions = plainKeyboard,
)

@Composable
internal fun PlainField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    look: FieldLook = FieldLook(keyboard = KeyboardOptions.Default),
    trailing: (@Composable () -> Unit)? = null,
) = OutlinedTextField(
    state,
    modifier.fillMaxWidth(),
    label = { Text(label) },
    trailingIcon = trailing,
    supportingText = look.help?.let { { Text(it) } },
    isError = look.isWrong,
    keyboardOptions = look.keyboard,
    lineLimits = TextFieldLineLimits.SingleLine,
)

/** With [onChange] null it cannot be switched. */
@Composable
internal fun SwitchRow(
    title: String,
    help: String?,
    isOn: Boolean,
    modifier: Modifier = Modifier,
    onChange: ((Boolean) -> Unit)?,
) {
    // Also one that cannot be changed tells a screen reader what it is, and how it stands
    val switch = Modifier.toggleable(isOn, onChange != null, Role.Switch) { onChange?.invoke(it) }
    Row(
        modifier.then(switch).fillMaxWidth().heightIn(min = LocalMeasures.current.target),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            val muted = LocalColours.current.onSurfaceVariant
            help?.let { Text(it, color = muted, style = MaterialTheme.typography.bodyMedium) }
        }
        Switch(isOn, null, enabled = onChange != null)
    }
}

/** Before a connection on which others can read along (REQ-NF-020). */
@Composable
internal fun PlainQuestion(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) = Question(
    stringResource(Res.string.tls_question),
    stringResource(Res.string.tls_switch_off),
    onCancel,
    stringResource(Res.string.tls_question_text),
    onConfirm = onConfirm,
)

/** The nodes to map, each with whose position its points take, and the choice for all of them. */
@Composable
internal fun NodesField(form: ProfileForm) {
    val profile = form.profile
    var asked by remember { mutableStateOf<String?>(null) }
    var isAdding by remember { mutableStateOf(false) }
    Card {
        Column(Modifier.padding(start = 12.dp)) {
            val muted = LocalColours.current.onSurfaceVariant
            val name = stringResource(Res.string.field_nodes)
            Text(name, Modifier.padding(top = 8.dp), muted, style = MaterialTheme.typography.labelMedium)
            for (node in profile.deviceIds) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(top = 8.dp)) {
                        Text(node, style = MaterialTheme.typography.titleSmall)
                        ModeLine(profile.modeOf(node), null, { asked = node })
                    }
                    val remove = { form.change { it.copy(deviceIds = it.deviceIds - node) } }
                    IconButton(remove, Modifier.size(LocalMeasures.current.target)) {
                        Icon(Symbol.CLOSE.vector, stringResource(Res.string.remove_node, node), tint = muted)
                    }
                }
                HorizontalDivider(color = LocalColours.current.outline)
            }
            Link(stringResource(Res.string.add_node), Modifier.fillMaxWidth()) { isAdding = true }
        }
    }
    SwitchRow(
        stringResource(Res.string.all_nodes),
        stringResource(Res.string.all_nodes_help),
        profile.allNodes,
    ) { isOn ->
        form.change { it.copy(allNodes = isOn) }
    }
    asked?.let { node ->
        val choose = { mode: PositionMode -> form.change { it.withMode(node, NodeMode(mode, setByUser = true)) } }
        PositionSheet(node, profile.modeOf(node), null, choose) { asked = null }
    }
    if (isAdding) AddNode(form, { isAdding = false })
}

@Composable
internal fun AddNode(
    form: ProfileForm,
    onClose: () -> Unit,
    onAdded: () -> Unit = {},
) {
    val state = remember { TextFieldState() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val name = state.text.toString().trim()
    val problem = form.spec[ProfileField.DEVICE_IDS]?.problem(name)
    val isKnown = form.profile.deviceIds.any { it.equals(name, ignoreCase = true) }
    val add = {
        if (!isKnown) form.change { it.copy(deviceIds = it.deviceIds + name) }
        onClose()
        onAdded()
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(Res.string.add_node)) },
        text = {
            val usesEui =
                form.spec.type.let {
                    it == NetworkServerType.CHIRPSTACK_V4 ||
                        it == NetworkServerType.CHIRPSTACK_V4_PROXY
                }
            val label = stringResource(if (usesEui) Res.string.node_eui else Res.string.node_id)
            val look = FieldLook(problem?.text?.let { stringResource(it) })
            PlainField(state, label, Modifier.focusRequester(focus), look)
        },
        confirmButton = {
            TextButton(add, enabled = name.isNotEmpty() && problem == null) { Text(stringResource(Res.string.add)) }
        },
        dismissButton = { TextButton(onClose) { Text(stringResource(Res.string.cancel)) } },
    )
}
