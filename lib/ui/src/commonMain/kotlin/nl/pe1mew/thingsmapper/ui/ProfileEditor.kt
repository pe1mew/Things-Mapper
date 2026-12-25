// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileFieldSpec
import nl.pe1mew.thingsmapper.core.SaveEffect
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.UploadSettings

/** What the editor asks before it goes on. */
internal sealed interface EditorQuestion {
    data class Save(
        val effect: SaveEffect,
    ) : EditorQuestion

    data object Discard : EditorQuestion
}

/** The profile that is opened, and its [secret], which may be empty. */
internal class EditorStart(
    private val profile: Profile,
    private val secret: Secret,
    val isNew: Boolean,
) {
    fun form(forms: List<ProfileFieldSpec>) = ProfileForm(forms.first { it.type == profile.type }, profile, secret)
}

/** The editing of one profile, from its opening until it is saved or left (SCR-08). */
@Stable
internal class ProfileEditor(
    private val app: Mapper,
    private val files: UserFiles?,
    start: EditorStart,
    private val scope: CoroutineScope,
    private val onEnd: () -> Unit,
) {
    private val linking = app.linking()

    var form by mutableStateOf(start.form(app.profiles.forms))
        private set
    var keys by mutableStateOf(KeyCheck(form, linking, scope))
        private set
    private var authority by mutableStateOf(AuthorityFile(form, linking, files, scope))
    private var paste: Job = scope.launch { followPaste(form) }

    /** While the connection is tested. */
    var search: NodeSearch? by mutableStateOf(null)
        private set
    var question: EditorQuestion? by mutableStateOf(null)
        private set

    /** Opened to choose a node and for nothing else: the choice is saved at once. */
    private var savesChoice = false

    val types: List<NetworkServerType> = if (start.isNew) app.profiles.forms.map { it.type } else emptyList()
    val showsAll: StateFlow<Boolean> = app.settings.observe(AppSettings.showAll)
    val hasCustom: StateFlow<Boolean> = app.settings.observe(UploadSettings.customEnabled)

    val topics: List<String> get() = linking.config(form.profile)?.topics.orEmpty()
    val ownAuthority: AuthorityState get() = authority.state

    fun on(event: EditorEvent) {
        when (event) {
            is EditorEvent.Choose -> choose(event.type)
            EditorEvent.Ask -> keys.ask()
            EditorEvent.Test -> test()
            EditorEvent.ChooseAuthority -> authority.choose()
            EditorEvent.Save -> save()
            EditorEvent.Back -> back()
        }
    }

    /** Another kind of network server; only of a new profile. */
    private fun choose(type: NetworkServerType) {
        val spec = app.profiles.forms.first { it.type == type }
        paste.cancel()
        form = ProfileForm(spec, app.profiles.new(spec))
        keys = KeyCheck(form, linking, scope)
        authority = AuthorityFile(form, linking, files, scope)
        paste = scope.launch { followPaste(form) }
    }

    fun test(savesChoice: Boolean = false) {
        this.savesChoice = savesChoice
        val profile = form.profile
        val key = form.key
        search = NodeSearch(profile, linking.config(profile)?.username) { linking.test(profile, key) }
    }

    fun useNodes() {
        val found = search ?: return
        form.change(found::use)
        search = null
        if (savesChoice) save()
    }

    private fun save() {
        scope.launch {
            val effect = app.profiles.effectOf(form.profile, form.key)
            if (effect == SaveEffect()) store() else question = EditorQuestion.Save(effect)
        }
    }

    /** *Cancel* of a question, whichever it is. */
    fun cancel() {
        question = null
    }

    fun confirm() {
        val asked = question
        question = null
        when (asked) {
            is EditorQuestion.Save -> {
                scope.launch { store() }
            }

            EditorQuestion.Discard -> {
                onEnd()
            }

            null -> {}
        }
    }

    /** From the test to the form, and from there to the list; a key that is shown only once must not get lost. */
    fun back() {
        when {
            search != null && !savesChoice -> search = null
            form.isChanged -> question = EditorQuestion.Discard
            else -> onEnd()
        }
    }

    private suspend fun store() {
        app.profiles.save(form.profile, form.key)
        onEnd()
    }

    /** `application@tenant`, as the console shows it, fills two fields when it is pasted (REQ-F-176). */
    private suspend fun followPaste(form: ProfileForm) {
        val field = form.texts[ProfileField.APPLICATION_ID] ?: return
        var before = field.text.toString()
        snapshotFlow { field.text.toString() }.collect { text ->
            val filled = form.spec.pasted(ProfileField.APPLICATION_ID, text)
            if (filled.size > 1 && text.isPastedInto(before)) form.fill(filled)
            before = field.text.toString()
        }
    }
}

/** Typing brings one character at a time. */
private fun String.isPastedInto(before: String): Boolean {
    val same = commonPrefixWith(before).length
    val rest = drop(same).commonSuffixWith(before.drop(same)).length
    return length - same - rest > 1
}
