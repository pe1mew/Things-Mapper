// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.EndpointAuth
import nl.pe1mew.thingsmapper.core.EndpointProblem
import nl.pe1mew.thingsmapper.core.PayloadFormat
import nl.pe1mew.thingsmapper.core.UploadChange
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.add_header
import nl.pe1mew.thingsmapper.ui.resources.auth
import nl.pe1mew.thingsmapper.ui.resources.auth_basic
import nl.pe1mew.thingsmapper.ui.resources.auth_basic_help
import nl.pe1mew.thingsmapper.ui.resources.auth_bearer
import nl.pe1mew.thingsmapper.ui.resources.auth_none
import nl.pe1mew.thingsmapper.ui.resources.auth_token
import nl.pe1mew.thingsmapper.ui.resources.failing
import nl.pe1mew.thingsmapper.ui.resources.failing_on
import nl.pe1mew.thingsmapper.ui.resources.field_name
import nl.pe1mew.thingsmapper.ui.resources.format
import nl.pe1mew.thingsmapper.ui.resources.format_mapper
import nl.pe1mew.thingsmapper.ui.resources.format_uplink
import nl.pe1mew.thingsmapper.ui.resources.format_uplink_help
import nl.pe1mew.thingsmapper.ui.resources.header_value
import nl.pe1mew.thingsmapper.ui.resources.headers
import nl.pe1mew.thingsmapper.ui.resources.headers_help
import nl.pe1mew.thingsmapper.ui.resources.problem_address
import nl.pe1mew.thingsmapper.ui.resources.problem_basic
import nl.pe1mew.thingsmapper.ui.resources.problem_header_name
import nl.pe1mew.thingsmapper.ui.resources.problem_header_value
import nl.pe1mew.thingsmapper.ui.resources.problem_token
import nl.pe1mew.thingsmapper.ui.resources.profile_of_file
import nl.pe1mew.thingsmapper.ui.resources.remove_header
import nl.pe1mew.thingsmapper.ui.resources.save
import nl.pe1mew.thingsmapper.ui.resources.send_to_custom
import nl.pe1mew.thingsmapper.ui.resources.server_first
import nl.pe1mew.thingsmapper.ui.resources.server_help
import nl.pe1mew.thingsmapper.ui.resources.server_url
import nl.pe1mew.thingsmapper.ui.resources.server_url_help
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** *My server*: any address of the user's own choice; it names no service (FDS-10.4, REQ-C-013). */
@Composable
internal fun ServerPage(
    parts: SettingsParts,
    form: ServerForm,
) {
    val canChange = !parts.facts.isServerFixed
    val foot: (@Composable ColumnScope.() -> Unit) = {
        PageButtons {
            PageButton(stringResource(Res.string.save), isMain = true, form.canSave) { parts.on(SettingsEvent.Save) }
        }
    }
    SettingsPageOf(parts, foot.takeIf { canChange }) {
        val key = UploadSettings.customEnabled
        // Without an address there is nothing to switch on
        val canSwitch = parts.facts.server != null || parts.values[key]
        val change = parts.upload(key) { UploadChange.CustomEndpointOn(it) }.takeIf { canSwitch }
        val help = stringResource(if (canSwitch) Res.string.server_help else Res.string.server_first)
        val title = stringResource(Res.string.send_to_custom)
        SwitchRow(title, parts.help(key, help), parts.values[key], onChange = change)
        if (canChange) {
            Address(form)
            Format(form)
            if (parts.values.isShown(UploadSettings.headers) || form.headers.isNotEmpty()) Headers(form)
        } else {
            Text(parts.facts.server.orEmpty(), style = MaterialTheme.typography.bodyLarge)
            Note(stringResource(Res.string.profile_of_file))
        }
        SendFailing(parts)
    }
}

@Composable
private fun Address(form: ServerForm) {
    val problems = form.input.problems()
    val noAddress = Res.string.problem_address.takeIf { form.url.text.isNotBlank() && EndpointProblem.URL in problems }
    CheckedSecret(form.url, stringResource(Res.string.server_url), noAddress, Res.string.server_url_help)
    val names =
        listOf(
            EndpointAuth.NONE to stringResource(Res.string.auth_none),
            EndpointAuth.BEARER to stringResource(Res.string.auth_bearer),
            EndpointAuth.BASIC to stringResource(Res.string.auth_basic),
        )
    ChoiceRow(stringResource(Res.string.auth), names, form.auth) { form.auth = it }
    if (form.auth == EndpointAuth.NONE) return
    val isBasic = form.auth == EndpointAuth.BASIC
    val label = stringResource(if (isBasic) Res.string.auth_basic else Res.string.auth_token)
    val isWrong = form.credentials.text.isNotEmpty() && EndpointProblem.CREDENTIALS in problems
    val wrong = if (isBasic) Res.string.problem_basic else Res.string.problem_token
    CheckedSecret(form.credentials, label, wrong.takeIf { isWrong }, Res.string.auth_basic_help.takeIf { isBasic })
}

@Composable
private fun Format(form: ServerForm) {
    GroupTitle(stringResource(Res.string.format))
    Column(Modifier.selectableGroup()) {
        val mapper = stringResource(Res.string.format_mapper)
        RadioRow(mapper, form.format == PayloadFormat.INGRESS_V4) { form.format = PayloadFormat.INGRESS_V4 }
        val uplink = stringResource(Res.string.format_uplink)
        val help = stringResource(Res.string.format_uplink_help)
        RadioRow(uplink, form.format == PayloadFormat.TTS_UPLINK, help) { form.format = PayloadFormat.TTS_UPLINK }
    }
}

@Composable
private fun Headers(form: ServerForm) {
    GroupTitle(stringResource(Res.string.headers))
    Note(stringResource(Res.string.headers_help))
    val problems = form.input.problems()
    for (row in form.headers) {
        key(row) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                    PlainField(row.name, stringResource(Res.string.field_name), look = FieldLook())
                    SecretField(row.value, stringResource(Res.string.header_value), Modifier.fillMaxWidth())
                }
                IconButton({ form.headers.remove(row) }, Modifier.size(LocalMeasures.current.target)) {
                    val name = stringResource(Res.string.remove_header, row.name.text.toString())
                    Icon(Symbol.CLOSE.vector, name, tint = LocalColours.current.onSurfaceVariant)
                }
            }
        }
    }
    val wrong =
        mapOf(
            EndpointProblem.HEADER_NAME to Res.string.problem_header_name,
            EndpointProblem.HEADER_VALUE to Res.string.problem_header_value,
        )
    for ((problem, words) in wrong) if (problem in problems) Note(stringResource(words), isWarning = true)
    Link(stringResource(Res.string.add_header)) { form.headers += HeaderRow() }
}

/** The override of the upload check, with its warning as long as it is on (FDS-10.5, REQ-NF-007). */
@Composable
private fun SendFailing(parts: SettingsParts) {
    val key = UploadSettings.sendFailingCheck
    if (!parts.values.isShown(key)) return
    val isOn = parts.values[key]
    val change = parts.upload(key) { UploadChange.SendFailing(it) }
    SwitchRow(stringResource(Res.string.failing), parts.help(key), isOn, onChange = change)
    if (!isOn) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Symbol.WARNING.vector, null, tint = LocalColours.current.warnText)
        Note(stringResource(Res.string.failing_on), isWarning = true)
    }
}

/** A secret with what is [wrong] with it, once the user has left it; [help] until then. */
@Composable
internal fun CheckedSecret(
    state: TextFieldState,
    label: String,
    wrong: StringResource?,
    help: StringResource?,
) {
    var hasFocus by remember { mutableStateOf(false) }
    val problem = wrong.takeUnless { hasFocus }
    val place = Modifier.fillMaxWidth().onFocusChanged { hasFocus = it.hasFocus }
    SecretField(state, label, place, (problem ?: help)?.let { stringResource(it) }, problem != null)
}
