// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.map
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.add_profile
import nl.pe1mew.thingsmapper.ui.resources.change_profile_question
import nl.pe1mew.thingsmapper.ui.resources.choose_node
import nl.pe1mew.thingsmapper.ui.resources.copy_of
import nl.pe1mew.thingsmapper.ui.resources.delete
import nl.pe1mew.thingsmapper.ui.resources.delete_profile_question
import nl.pe1mew.thingsmapper.ui.resources.delete_profile_text
import nl.pe1mew.thingsmapper.ui.resources.discard
import nl.pe1mew.thingsmapper.ui.resources.discard_question
import nl.pe1mew.thingsmapper.ui.resources.duplicate
import nl.pe1mew.thingsmapper.ui.resources.edit
import nl.pe1mew.thingsmapper.ui.resources.encrypted
import nl.pe1mew.thingsmapper.ui.resources.enter_key
import nl.pe1mew.thingsmapper.ui.resources.export
import nl.pe1mew.thingsmapper.ui.resources.import_profile
import nl.pe1mew.thingsmapper.ui.resources.keep_editing
import nl.pe1mew.thingsmapper.ui.resources.missing_secret
import nl.pe1mew.thingsmapper.ui.resources.more_actions
import nl.pe1mew.thingsmapper.ui.resources.no_profiles
import nl.pe1mew.thingsmapper.ui.resources.not_encrypted
import nl.pe1mew.thingsmapper.ui.resources.profile_of_file
import nl.pe1mew.thingsmapper.ui.resources.profiles_note
import nl.pe1mew.thingsmapper.ui.resources.profiles_note_file
import nl.pe1mew.thingsmapper.ui.resources.save_gives_up_question
import nl.pe1mew.thingsmapper.ui.resources.save_gives_up_text
import nl.pe1mew.thingsmapper.ui.resources.save_stops_question
import nl.pe1mew.thingsmapper.ui.resources.save_stops_text
import nl.pe1mew.thingsmapper.ui.resources.screen_profiles
import nl.pe1mew.thingsmapper.ui.resources.show_code
import nl.pe1mew.thingsmapper.ui.resources.stop_and_change
import nl.pe1mew.thingsmapper.ui.resources.stop_and_save
import nl.pe1mew.thingsmapper.ui.resources.switch_off
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** SCR-07 and, while a profile is edited, SCR-08 in its place. */
@Composable
internal fun ProfilesScreen(
    state: ProfilesState,
    on: (ProfilesEvent) -> Unit,
    place: ScreenPlace,
    transfer: ProfileTransfer,
) {
    val editor = state.editor
    val search = editor?.search
    BackCloses(editor != null) { editor?.back() }
    when {
        editor == null -> ProfileList(state, on, place)
        search == null -> Editor(editor, place.room)
        else -> SearchPage(search, editor.form, place.room, editor::back, editor::useNodes)
    }
    transfer.step?.let { TransferSheets(it, transfer::on) }
    editor?.question?.let { EditorQuestions(it, editor::cancel, editor::confirm) }
}

@Composable
private fun Editor(
    editor: ProfileEditor,
    room: PaddingValues,
) {
    val showsAll by editor.showsAll.collectAsState()
    val hasCustom by editor.hasCustom.collectAsState()
    val look = FormLook(showsAll, hasCustom, editor.topics, editor.ownAuthority)
    EditorPage(EditorParts(editor.form, editor.types, editor.keys.status, look, editor::on), room)
}

@Composable
private fun EditorQuestions(
    question: EditorQuestion,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    when (question) {
        EditorQuestion.Discard -> {
            Question(
                stringResource(Res.string.discard_question),
                stringResource(Res.string.discard),
                onCancel,
                cancel = stringResource(Res.string.keep_editing),
                onConfirm = onConfirm,
            )
        }

        is EditorQuestion.Save -> {
            val (endsSession, givesUp) = question.effect
            val (title, action) =
                if (endsSession) {
                    Res.string.save_stops_question to Res.string.stop_and_save
                } else {
                    Res.string.save_gives_up_question to Res.string.switch_off
                }
            val lines =
                listOfNotNull(
                    phrase(Res.string.save_stops_text).takeIf { endsSession },
                    phrase(Res.string.save_gives_up_text, phrase(givesUp)).takeIf { givesUp > 0 },
                ).map { it.text() }
            Question(
                stringResource(title),
                stringResource(action),
                onCancel,
                lines.joinToString("\n"),
                onConfirm = onConfirm,
            )
        }
    }
}

@Composable
internal fun ProfileList(
    state: ProfilesState,
    on: (ProfilesEvent) -> Unit,
    place: ScreenPlace,
) {
    // The frame of the kiosk has the title already
    val title = stringResource(Res.string.screen_profiles).takeUnless { place.layout == AppLayout.KIOSK }
    val add: @Composable ColumnScope.() -> Unit = {
        PageButtons {
            if (state.hasFiles) {
                PageButton(stringResource(Res.string.import_profile), isMain = false) { on(ProfilesEvent.Import) }
            }
            PageButton(stringResource(Res.string.add_profile), isMain = true) { on(ProfilesEvent.Add) }
        }
    }
    Page(title, place.room, foot = add) {
        val rows = state.rows.orEmpty()
        Column(Modifier.selectableGroup(), Arrangement.spacedBy(12.dp)) {
            for (row in rows) key(row.profile.id) { ProfileCard(row, !state.isChoiceFixed, state.hasFiles, on) }
        }
        val note =
            when {
                state.rows == null -> null
                rows.isEmpty() -> Res.string.no_profiles
                state.isChoiceFixed -> Res.string.profiles_note_file
                else -> Res.string.profiles_note
            }
        note?.let {
            val colour = LocalColours.current.onSurfaceVariant
            Text(stringResource(it), color = colour, style = MaterialTheme.typography.bodyMedium)
        }
    }
    state.question?.let { ProfileQuestions(it, on) }
}

@Composable
private fun ProfileCard(
    row: ProfileRow,
    canChoose: Boolean,
    hasFiles: Boolean,
    on: (ProfilesEvent) -> Unit,
) {
    val profile = row.profile
    val muted = LocalColours.current.onSurfaceVariant
    val small = MaterialTheme.typography.bodyMedium
    val choice =
        Modifier.selectable(row.isActive, canChoose, Role.RadioButton) {
            if (!row.isActive) on(ProfilesEvent.Choose(profile))
        }
    Card(isChosen = row.isActive) {
        Row(choice.padding(start = 12.dp, top = 8.dp, bottom = 8.dp)) {
            RadioButton(row.isActive, null, Modifier.padding(top = 12.dp), canChoose)
            Column(Modifier.weight(1f).padding(start = 12.dp, top = 8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val name = Modifier.weight(1f, fill = false)
                    val style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                    Text(profile.name, name, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Badge(stringResource(profile.type.badge))
                }
                Text(profile.host, color = muted, style = small, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Encryption(profile)
                if (profile.id.isOfFile) Text(stringResource(Res.string.profile_of_file), color = muted, style = small)
                if (row.lacksKey) {
                    val text = stringResource(Res.string.missing_secret)
                    Text(text, color = LocalColours.current.warnText, style = small)
                }
                if (!profile.id.isOfFile) Remedy(row, on)
            }
            ActionsMenu(row, hasFiles, on)
        }
    }
}

/** What has to be done before it can start. */
@Composable
private fun Remedy(
    row: ProfileRow,
    on: (ProfilesEvent) -> Unit,
) = when {
    row.lacksKey -> Link(stringResource(Res.string.enter_key)) { on(ProfilesEvent.Edit(row.profile)) }
    !row.profile.hasNode -> Link(stringResource(Res.string.choose_node)) { on(ProfilesEvent.ChooseNode(row.profile)) }
    else -> Unit
}

@Composable
private fun Badge(text: String) {
    val colours = LocalColours.current
    val look = Modifier.border(1.dp, colours.onSurfaceVariant, CircleShape).padding(horizontal = 8.dp, vertical = 1.dp)
    val style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
    Text(text, look, colours.onSurfaceVariant, style = style, maxLines = 1)
}

@Composable
private fun Encryption(profile: Profile) =
    Row(
        Modifier.padding(top = 4.dp),
        Arrangement.spacedBy(6.dp),
        Alignment.CenterVertically,
    ) {
        val colours = LocalColours.current
        val (icon, word) =
            if (profile.tls) {
                Symbol.LOCKED to Res.string.encrypted
            } else {
                Symbol.UNLOCKED to Res.string.not_encrypted
            }
        val colour = if (profile.tls) colours.onSurface else colours.warnText
        Icon(icon.vector, null, Modifier.size(LocalMeasures.current.icon), colour)
        val words = joined(listOf(phrase(word), profile.nodes))
        Text(words.text(), color = colour, style = MaterialTheme.typography.bodyMedium)
    }

@Composable
private fun ActionsMenu(
    row: ProfileRow,
    hasFiles: Boolean,
    on: (ProfilesEvent) -> Unit,
) = Box {
    var isOpen by remember { mutableStateOf(false) }
    val profile = row.profile
    IconButton({ isOpen = true }, Modifier.size(LocalMeasures.current.target)) {
        Icon(Symbol.ACTIONS.vector, stringResource(Res.string.more_actions, profile.name))
    }
    val copy = stringResource(Res.string.copy_of, profile.name)
    val isOwn = !profile.id.isOfFile
    val actions =
        listOfNotNull(
            Action(Res.string.edit, ProfilesEvent.Edit(profile)).takeIf { isOwn },
            Action(Res.string.duplicate, ProfilesEvent.Duplicate(profile, copy)),
            Action(Res.string.export, ProfilesEvent.Export(profile)).takeIf { isOwn && hasFiles },
            Action(Res.string.show_code, ProfilesEvent.ShowCode(profile)).takeIf { isOwn },
            Action(Res.string.delete, ProfilesEvent.Delete(profile), !row.isMapped).takeIf { isOwn },
        )
    DropdownMenu(isOpen, { isOpen = false }) {
        for (action in actions) {
            DropdownMenuItem({ Text(stringResource(action.name)) }, enabled = action.isPossible, onClick = {
                isOpen = false
                on(action.event)
            })
        }
    }
}

private class Action(
    val name: StringResource,
    val event: ProfilesEvent,
    val isPossible: Boolean = true,
)

@Composable
private fun ProfileQuestions(
    question: ProfileQuestion,
    on: (ProfilesEvent) -> Unit,
) {
    val name = question.profile.name
    val cancel = { on(ProfilesEvent.Cancel) }
    val confirm = { on(ProfilesEvent.Confirm) }
    when (question) {
        is ProfileQuestion.Change -> {
            val title = stringResource(Res.string.change_profile_question, name)
            Question(title, stringResource(Res.string.stop_and_change), cancel, onConfirm = confirm)
        }

        is ProfileQuestion.Delete -> {
            val title = stringResource(Res.string.delete_profile_question, name)
            val text = stringResource(Res.string.delete_profile_text)
            Question(title, stringResource(Res.string.delete), cancel, text, onConfirm = confirm)
        }
    }
}
