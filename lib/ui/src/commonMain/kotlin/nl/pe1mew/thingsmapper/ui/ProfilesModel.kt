// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileService
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.StartProblem

/** A profile in the list. */
@Immutable
internal data class ProfileRow(
    val profile: Profile,
    val isActive: Boolean = false,
    /** A session runs with it. */
    val isMapped: Boolean = false,
    /** It cannot start before the user has entered the key (again). */
    val lacksKey: Boolean = false,
)

internal sealed interface ProfileQuestion {
    val profile: Profile

    /** While a session runs. */
    data class Change(
        override val profile: Profile,
    ) : ProfileQuestion

    data class Delete(
        override val profile: Profile,
    ) : ProfileQuestion
}

@Immutable
internal data class ProfilesState(
    /** Null until they are read. */
    val rows: List<ProfileRow>? = null,
    val isChoiceFixed: Boolean = false,
    /** To import and export with. */
    val hasFiles: Boolean = false,
    val question: ProfileQuestion? = null,
    /** The profile that is being edited, in place of the list. */
    val editor: ProfileEditor? = null,
)

internal sealed interface ProfilesEvent {
    data class Choose(
        val profile: Profile,
    ) : ProfilesEvent

    data object Add : ProfilesEvent

    data class Edit(
        val profile: Profile,
    ) : ProfilesEvent

    data class ChooseNode(
        val profile: Profile,
    ) : ProfilesEvent

    data class Duplicate(
        val profile: Profile,
        val name: String,
    ) : ProfilesEvent

    data class Delete(
        val profile: Profile,
    ) : ProfilesEvent

    data class Export(
        val profile: Profile,
    ) : ProfilesEvent

    data class ShowCode(
        val profile: Profile,
    ) : ProfilesEvent

    data object Import : ProfilesEvent

    data object Confirm : ProfilesEvent

    data object Cancel : ProfilesEvent

    /** The active one, because of what went wrong with it. */
    data object EditActive : ProfilesEvent

    /** What the map says to be missing for a start. */
    data class Solve(
        val problem: StartProblem,
    ) : ProfilesEvent
}

/** SCR-07, and the editor that opens from it. */
internal class ProfilesModel(
    private val app: Mapper,
    private val system: SystemParts = SystemParts(),
) : ScreenModel<ProfilesState, ProfilesEvent>() {
    private val profiles = app.profiles
    private val question = MutableStateFlow<ProfileQuestion?>(null)
    private val editor = MutableStateFlow<ProfileEditor?>(null)

    /** A profile that has come without its key asks for it at once. */
    val transfer =
        ProfileTransfer(app, system, viewModelScope) { profile -> profile.takeIf { it.lacksKey }?.let { edit(it) } }

    override val state: StateFlow<ProfilesState> =
        combine(
            profiles.all,
            app.activeProfile,
            profiles.running,
            question,
            editor,
        ) { all, active, running, asked, open ->
            val rows = all.map { ProfileRow(it, it.id == active?.id, it.id == running, it.lacksKey) }
            ProfilesState(rows, profiles.isChoiceFixed, system.files != null, asked, open)
        }.asState(ProfilesState())

    private val Profile.lacksKey: Boolean get() = secretRef == null && profiles.needsKey(this)

    override fun on(event: ProfilesEvent) {
        viewModelScope.launch {
            when (event) {
                is ProfilesEvent.Choose -> choose(event.profile)
                ProfilesEvent.Add -> edit(null)
                is ProfilesEvent.Edit -> edit(event.profile)
                is ProfilesEvent.ChooseNode -> edit(event.profile)?.test(savesChoice = true)
                is ProfilesEvent.Duplicate -> profiles.duplicate(event.profile, event.name)
                is ProfilesEvent.Delete -> question.value = ProfileQuestion.Delete(event.profile)
                is ProfilesEvent.Export -> transfer.export(event.profile, asCode = false)
                is ProfilesEvent.ShowCode -> transfer.export(event.profile, asCode = true)
                ProfilesEvent.Import -> transfer.on(TransferEvent.Import)
                ProfilesEvent.Confirm -> confirm()
                ProfilesEvent.Cancel -> question.value = null
                is ProfilesEvent.Solve -> solve(event.problem)
                ProfilesEvent.EditActive -> solve(null)
            }
        }
    }

    private suspend fun choose(profile: Profile) {
        if (profiles.running.first() == null) {
            profiles.activate(profile.id)
        } else {
            question.value = ProfileQuestion.Change(profile)
        }
    }

    private suspend fun confirm() {
        val asked = question.value
        question.value = null
        when (asked) {
            is ProfileQuestion.Change -> {
                profiles.activate(asked.profile.id)
            }

            is ProfileQuestion.Delete -> {
                profiles.delete(asked.profile)
            }

            null -> {}
        }
    }

    private suspend fun solve(problem: StartProblem?) {
        // What the user was typing comes first
        if (editor.value != null) return
        val profile = app.activeProfile.first()
        when {
            profile == null -> {
                edit(null)
            }

            profile.id.isOfFile -> {}

            problem == StartProblem.NO_NODE -> {
                edit(profile)?.test(savesChoice = true)
            }

            else -> {
                edit(profile)
            }
        }
    }

    /** A new profile when [profile] is null. Null when this build has no form for it. */
    private suspend fun edit(profile: Profile?): ProfileEditor? {
        val start = profile ?: profiles.forms.firstOrNull()?.let(profiles::new)
        if (start == null || profiles.forms.none { it.type == start.type }) return null
        val secret = profiles.secretOf(start) ?: Secret("")
        val scope = CoroutineScope(viewModelScope.coroutineContext + SupervisorJob(viewModelScope.coroutineContext.job))
        val new =
            ProfileEditor(app, system.files, EditorStart(start, secret, profile == null), scope) {
                editor.value = null
                scope.cancel()
            }
        editor.value = new
        return new
    }
}

/** Whether the network server lets nobody in without a key or password. */
internal fun ProfileService.needsKey(profile: Profile): Boolean =
    forms.find { it.type == profile.type }?.get(ProfileField.SECRET)?.required == true
