// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.map
import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.FieldProblem
import nl.pe1mew.thingsmapper.core.KeyAnswer
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileFieldRule
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.choose
import nl.pe1mew.thingsmapper.ui.resources.contribute
import nl.pe1mew.thingsmapper.ui.resources.contribute_help
import nl.pe1mew.thingsmapper.ui.resources.contribute_needs_name
import nl.pe1mew.thingsmapper.ui.resources.edit_profile
import nl.pe1mew.thingsmapper.ui.resources.field_name
import nl.pe1mew.thingsmapper.ui.resources.field_tls
import nl.pe1mew.thingsmapper.ui.resources.field_type
import nl.pe1mew.thingsmapper.ui.resources.key_ask
import nl.pe1mew.thingsmapper.ui.resources.key_help
import nl.pe1mew.thingsmapper.ui.resources.list_and
import nl.pe1mew.thingsmapper.ui.resources.network_name_help
import nl.pe1mew.thingsmapper.ui.resources.new_profile
import nl.pe1mew.thingsmapper.ui.resources.save
import nl.pe1mew.thingsmapper.ui.resources.send_to_custom
import nl.pe1mew.thingsmapper.ui.resources.still_needed
import nl.pe1mew.thingsmapper.ui.resources.test_connection
import nl.pe1mew.thingsmapper.ui.resources.tls_off
import nl.pe1mew.thingsmapper.ui.resources.tls_port
import nl.pe1mew.thingsmapper.ui.resources.tls_question
import nl.pe1mew.thingsmapper.ui.resources.tls_question_text
import nl.pe1mew.thingsmapper.ui.resources.tls_switch_off
import nl.pe1mew.thingsmapper.ui.resources.try_again
import org.jetbrains.compose.resources.stringResource

internal sealed interface EditorEvent {
    data class Choose(
        val type: NetworkServerType,
    ) : EditorEvent

    /** Looks up the key. */
    data object Ask : EditorEvent

    data object Test : EditorEvent

    data object Save : EditorEvent

    data object Back : EditorEvent
}

/** What the form shows beside the [form] itself. */
@Immutable
internal class EditorParts(
    val form: ProfileForm,
    /** To choose from for a new profile; empty for a stored one, whose kind stays. */
    val types: List<NetworkServerType>,
    val key: KeyStatus?,
    val look: FormLook,
    val on: (EditorEvent) -> Unit,
)

internal data class FormLook(
    /** *Show all settings* (REQ-F-197). */
    val showsAll: Boolean = false,
    /** The user has set up a server of their own for the uploads. */
    val hasCustom: Boolean = false,
    /** What a session would listen to. */
    val topics: List<String> = emptyList(),
)

/** SCR-08, drawn from the description of the kind of server (TDS-4.4). */
@Composable
internal fun EditorPage(
    parts: EditorParts,
    room: PaddingValues,
) {
    val form = parts.form
    val title = stringResource(if (parts.types.isEmpty()) Res.string.edit_profile else Res.string.new_profile)
    val hasServer = listOf(ProfileField.HOST, ProfileField.SECRET, ProfileField.APPLICATION_ID, ProfileField.PORT)
    val foot: @Composable ColumnScope.() -> Unit = {
        Needed(form)
        PageButtons {
            val canTest = hasServer.none { form.problems[it]?.blocks == true }
            val test = stringResource(Res.string.test_connection)
            PageButton(test, isMain = false, canTest) { parts.on(EditorEvent.Test) }
            PageButton(stringResource(Res.string.save), isMain = true, form.canSave) { parts.on(EditorEvent.Save) }
        }
    }
    val nameOfNetwork = remember { FocusRequester() }
    Page(title, room, { parts.on(EditorEvent.Back) }, foot) {
        TypeField(parts)
        for (rule in form.spec.fields(DetailLevel.BASIC)) {
            if (rule.field == ProfileField.DEVICE_IDS) PlainField(form.name, stringResource(Res.string.field_name))
            FieldOf(rule, parts, nameOfNetwork)
        }
        UploadSwitches(form, parts.look.hasCustom, nameOfNetwork)
        MoreOptions(parts)
    }
}

/** What *Save* waits for. */
@Composable
private fun Needed(form: ProfileForm) {
    val type = form.spec.type
    val names =
        form.problems
            .filterValues { it == FieldProblem.EMPTY }
            .keys
            .map { phrase(it.label(type)) }
    if (names.isEmpty()) return
    val all = names.reduce { some, next -> phrase(Res.string.list_and, some, next) }
    val colour = LocalColours.current.onSurfaceVariant
    Text(phrase(Res.string.still_needed, all).text(), color = colour, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun TypeField(parts: EditorParts) {
    var isOpen by remember { mutableStateOf(false) }
    val now = stringResource(parts.form.spec.type.title)
    val label = stringResource(Res.string.field_type)
    if (parts.types.size < 2) {
        Column {
            val muted = LocalColours.current.onSurfaceVariant
            Text(label, color = muted, style = MaterialTheme.typography.labelMedium)
            Text(now, style = MaterialTheme.typography.bodyLarge)
        }
        return
    }
    Box {
        val state = remember(now) { TextFieldState(now) }
        OutlinedTextField(state, Modifier.fillMaxWidth(), readOnly = true, label = { Text(label) }, trailingIcon = {
            Icon(Symbol.FOLD_OUT.vector, null)
        })
        val whole = Modifier.matchParentSize().clip(RoundedCornerShape(4.dp))
        Box(
            whole.clickable(
                onClickLabel = stringResource(Res.string.choose),
                role = Role.DropdownList,
            ) { isOpen = true },
        )
        DropdownMenu(isOpen, { isOpen = false }) {
            for (type in parts.types) {
                DropdownMenuItem({ Text(stringResource(type.title)) }, onClick = {
                    isOpen = false
                    if (type != parts.form.spec.type) parts.on(EditorEvent.Choose(type))
                })
            }
        }
    }
}

/** One of the fields that every user sees. */
@Composable
private fun FieldOf(
    rule: ProfileFieldRule,
    parts: EditorParts,
    nameOfNetwork: FocusRequester,
) {
    val form = parts.form
    when (rule.field) {
        ProfileField.HOST -> {
            HostField(form, rule.presets)
        }

        ProfileField.SECRET -> {
            KeyField(parts)
        }

        ProfileField.APPLICATION_ID -> {
            val fields = listOf(rule.field, ProfileField.TENANT_ID).filter { it in form.texts }
            // Beside each other a name of large letters would not fit
            if (isLargePrint()) {
                for (field in fields) RuledField(form, field)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (field in fields) RuledField(form, field, Modifier.weight(1f))
                }
            }
        }

        // Beside the application
        ProfileField.TENANT_ID -> {}

        ProfileField.TLS -> {
            TlsSwitch(form)
        }

        ProfileField.DEVICE_IDS -> {
            NodesField(form)
        }

        ProfileField.NETWORK_NAME -> {
            val help = stringResource(Res.string.network_name_help)
            RuledField(form, rule.field, Modifier.focusRequester(nameOfNetwork), help = help)
        }

        else -> {
            RuledField(form, rule.field)
        }
    }
}

@Composable
private fun HostField(
    form: ProfileForm,
    presets: List<String>,
) = Box {
    var isOpen by remember { mutableStateOf(false) }
    val more: (@Composable () -> Unit)? =
        if (presets.isEmpty()) {
            null
        } else {
            {
                IconButton({ isOpen = true }, Modifier.size(LocalMeasures.current.target)) {
                    Icon(Symbol.FOLD_OUT.vector, stringResource(Res.string.choose))
                }
            }
        }
    RuledField(form, ProfileField.HOST, trailing = more)
    DropdownMenu(isOpen, { isOpen = false }) {
        for (host in presets) {
            DropdownMenuItem({ Text(host) }, onClick = {
                isOpen = false
                form.fill(mapOf(ProfileField.HOST to host))
            })
        }
    }
}

/** With what is wrong with the key, or what the server says of it. */
@Composable
private fun KeyField(parts: EditorParts) =
    Column {
        val form = parts.form
        val type = form.spec.type
        val problem = form.problems[ProfileField.SECRET]?.text
        val isEmpty = form.secret.text.isEmpty()
        val help = problem ?: Res.string.key_help.takeIf { type == NetworkServerType.TTS_V3 && isEmpty }
        SecretField(
            form.secret,
            stringResource(ProfileField.SECRET.label(type)),
            Modifier.fillMaxWidth(),
            help?.let { stringResource(it) },
            isWrong = problem != null,
        )
        parts.key?.let { KeyLine(it, form) { parts.on(EditorEvent.Ask) } }
    }

@Composable
private fun KeyLine(
    status: KeyStatus,
    form: ProfileForm,
    onAsk: () -> Unit,
) = Column(Modifier.padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
    status.words()?.let { (words, tone) ->
        val colours = LocalColours.current
        Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
            val size = Modifier.size(18.dp)
            when {
                status is KeyStatus.Asking -> CircularProgressIndicator(size, colours.primary, strokeWidth = 2.dp)
                tone == Tone.OK -> Icon(Symbol.TICK.vector, null, size, colours.ok)
            }
            val colour = if (tone == Tone.WARN) colours.warnText else colours.onSurface
            Text(words.text(), color = colour, style = MaterialTheme.typography.bodyMedium)
        }
    }
    val answer = (status as? KeyStatus.Answered)?.answer
    when {
        status is KeyStatus.MayAsk -> {
            Link(stringResource(Res.string.key_ask, status.host), onClick = onAsk)
        }

        answer == KeyAnswer.NoAnswer -> {
            Link(stringResource(Res.string.try_again), onClick = onAsk)
        }

        answer == KeyAnswer.Unknown -> {
            // The key goes to another server only when the user chooses it (ADR-0011 D1)
            for (host in form.spec[ProfileField.HOST]?.presets.orEmpty() - status.host) {
                Link(stringResource(Res.string.key_ask, host)) { form.fill(mapOf(ProfileField.HOST to host)) }
            }
        }
    }
}

@Composable
private fun TlsSwitch(form: ProfileForm) {
    var isAsking by remember { mutableStateOf(false) }
    val profile = form.profile
    val help =
        if (profile.tls) {
            stringResource(Res.string.tls_port, profile.port.toString())
        } else {
            stringResource(Res.string.tls_off)
        }
    SwitchRow(stringResource(Res.string.field_tls), help, profile.tls) { isOn ->
        if (isOn) form.encrypt(true) else isAsking = true
    }
    if (isAsking) {
        val title = stringResource(Res.string.tls_question)
        val close = { isAsking = false }
        Question(
            title,
            stringResource(Res.string.tls_switch_off),
            close,
            stringResource(Res.string.tls_question_text),
        ) {
            close()
            form.encrypt(false)
        }
    }
}

@Composable
private fun UploadSwitches(
    form: ProfileForm,
    hasCustom: Boolean,
    nameOfNetwork: FocusRequester,
) {
    val profile = form.profile
    val contribute = stringResource(Res.string.contribute)
    if (form.canContribute) {
        SwitchRow(contribute, stringResource(Res.string.contribute_help), profile.contribute) { isOn ->
            form.change { it.copy(contribute = isOn) }
        }
    } else {
        val help = stringResource(Res.string.contribute_needs_name)
        val lead = Modifier.clickable(onClickLabel = help) { nameOfNetwork.requestFocus() }
        SwitchRow(contribute, help, isOn = false, lead, onChange = null)
    }
    if (hasCustom) {
        SwitchRow(stringResource(Res.string.send_to_custom), null, profile.sendToCustom) { isOn ->
            form.change { it.copy(sendToCustom = isOn) }
        }
    }
}
