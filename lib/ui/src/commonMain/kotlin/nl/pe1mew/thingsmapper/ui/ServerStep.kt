// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.OnboardingStep
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.error
import nl.pe1mew.thingsmapper.core.with
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.connect
import nl.pe1mew.thingsmapper.ui.resources.connecting
import nl.pe1mew.thingsmapper.ui.resources.get_key
import nl.pe1mew.thingsmapper.ui.resources.key_right_help
import nl.pe1mew.thingsmapper.ui.resources.key_step_1
import nl.pe1mew.thingsmapper.ui.resources.key_step_2
import nl.pe1mew.thingsmapper.ui.resources.key_step_3
import nl.pe1mew.thingsmapper.ui.resources.key_step_4
import nl.pe1mew.thingsmapper.ui.resources.login_title
import nl.pe1mew.thingsmapper.ui.resources.next
import nl.pe1mew.thingsmapper.ui.resources.open_console
import nl.pe1mew.thingsmapper.ui.resources.skip
import nl.pe1mew.thingsmapper.ui.resources.without_network_name
import org.jetbrains.compose.resources.stringResource

/** The key or the login, whichever the kind of server wants. */
@Composable
internal fun ServerStep(
    connecting: Connecting,
    parts: OnboardingParts,
) {
    val showsAll by connecting.editor.showsAll.whileShown()
    val editor = connecting.editor
    val look = FormLook(showsAll, topics = editor.topics, authority = editor.ownAuthority)
    val form = EditorParts(editor.form, emptyList(), editor.keys.status, look, editor::on)
    if (editor.form.spec.type == NetworkServerType.TTS_V3) {
        KeyPage(form, connecting.isAccepted, parts)
    } else {
        LoginPage(form, connecting.search, parts, connecting::connect)
    }
}

/** With the steps in the words of the console (FDS-12.1). */
@Composable
internal fun KeyPage(
    editor: EditorParts,
    /** The key is stored: only then there is something to go on with. */
    isAccepted: Boolean,
    parts: OnboardingParts,
) = StepPage(OnboardingStep.SERVER, stringResource(Res.string.get_key), parts.back, {
    if (isAccepted) {
        PageButtons {
            PageButton(stringResource(Res.string.next), isMain = true) { parts.on(OnboardingEvent.Listen) }
        }
    } else {
        Skip(parts)
    }
}) {
    val form = editor.form
    HostField(form, form.spec[ProfileField.HOST]?.presets.orEmpty())
    val steps = Res.string.run { listOf(key_step_1, key_step_2, key_step_3, key_step_4) }
    for ((index, step) in steps.withIndex()) NumberedLine(index + 1, stringResource(step))
    val hasHost = ProfileField.HOST !in form.problems
    Console("https://${form.profile.host}/console/".takeIf { hasHost }) // no text
    PastedKey(editor)
    Note(stringResource(Res.string.key_right_help))
}

@Composable
private fun NumberedLine(
    number: Int,
    text: String,
) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    val colours = LocalColours.current
    Box(Modifier.size(24.dp).background(colours.primary, CircleShape), Alignment.Center) {
        // No larger with the letters of the user: the circle would be too small
        val size = with(LocalDensity.current) { 14.dp.toSp() }
        Text("$number", color = colours.onPrimary, fontSize = size, lineHeight = size)
    }
    Text(text, Modifier.weight(1f))
}

/** Opens in the browser. */
@Composable
private fun Console(address: String?) {
    val browser = LocalUriHandler.current
    var hasFailed by remember(address) { mutableStateOf(false) }
    PageButtons {
        PageButton(stringResource(Res.string.open_console), isMain = false, address != null) {
            hasFailed = address != null && runCatching { browser.openUri(address) }.isFailure
        }
    }
    // Whatever the system has to say about it, the address itself helps
    if (hasFailed && address != null) Note(address)
}

/** The clipboard is read only when the user presses *Paste*. */
@Composable
private fun PastedKey(editor: EditorParts) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    KeyField(editor) {
        scope.launch {
            val text = clipboard.getClipEntry()?.words()?.trim()
            if (!text.isNullOrEmpty()) editor.form.secret.fill(text)
        }
    }
}

/** For a server of one's own: the fields of the editor without the nodes (FDS-1.3). */
@Composable
internal fun LoginPage(
    editor: EditorParts,
    /** The attempt to sign in, null before the first one. */
    search: NodeSearch?,
    parts: OnboardingParts,
    onConnect: () -> Unit,
) {
    val form = editor.form
    val failure = search?.state?.failure
    val isBusy = search != null && failure == null
    val nameOfNetwork = remember { FocusRequester() }
    StepPage(OnboardingStep.SERVER, stringResource(Res.string.login_title), parts.back, {
        PageButtons {
            PageButton(stringResource(Res.string.skip), isMain = false, onClick = parts.next)
            val name = if (isBusy) Res.string.connecting else Res.string.connect
            PageButton(stringResource(name), isMain = true, form.canSave && !isBusy, onConnect)
        }
    }) {
        val style = MaterialTheme.typography.bodyMedium
        failure?.let {
            val live = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            Text(it.words().text(), live, LocalColours.current.error, style = style)
        }
        val contributes = parts.state.contributes == true
        for (rule in form.spec.fields(DetailLevel.BASIC)) {
            when (rule.field) {
                ProfileField.DEVICE_IDS -> {}

                ProfileField.NETWORK_NAME -> {
                    if (contributes) FieldOf(rule, editor, nameOfNetwork)
                }

                else -> {
                    FieldOf(rule, editor, nameOfNetwork)
                }
            }
        }
        if (contributes && !form.canContribute) Note(stringResource(Res.string.without_network_name))
        MoreOptions(editor)
    }
}
