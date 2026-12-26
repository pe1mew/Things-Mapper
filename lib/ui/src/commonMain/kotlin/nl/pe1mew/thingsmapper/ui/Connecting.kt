// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.ConnectionTestState
import nl.pe1mew.thingsmapper.core.KeyAnswer
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.Mapper

/**
 * The way to the first profile: a server, its key or login, and the nodes that it hears (FDS-12.1, step 3). The
 * profile is stored as soon as the server accepts the key, which its console shows only once.
 */
@Stable
internal class Connecting(
    private val app: Mapper,
    files: UserFiles?,
    start: EditorStart,
    private val scope: CoroutineScope,
    /** The server has accepted what was filled in. */
    private val onAccepted: suspend () -> Unit,
) {
    val editor = ProfileEditor(app, files, start, scope) {}
    val form: ProfileForm = editor.form

    /** Null while nothing is tried. */
    val search: NodeSearch? get() = editor.search

    /** What the form holds is stored. */
    var isAccepted by mutableStateOf(!start.isNew)
        private set

    init {
        scope.launch {
            snapshotFlow { editor.keys.status }.collect { if (it.canRead && form.canSave) accept() }
        }
        scope.launch {
            snapshotFlow { search?.state?.isSignedIn == true }.collect { if (it && !isAccepted) accept() }
        }
    }

    /** Signs in; a server that says what a key is for has done so before. */
    fun connect() {
        isAccepted = false
        editor.test()
    }

    /** Listens with the stored profile. */
    fun listen() {
        if (search == null) editor.test()
    }

    fun stop() {
        if (search != null) editor.back()
    }

    private suspend fun accept() {
        store()
        isAccepted = true
        listen()
        onAccepted()
    }

    suspend fun useNodes() {
        editor.useNodes()
        store()
    }

    private suspend fun store() {
        val profile = form.profile
        app.profiles.save(profile, form.key)
        if (app.profiles.running.first() == null) app.profiles.activate(profile.id)
    }

    fun close() = scope.cancel()
}

private val KeyStatus?.canRead: Boolean
    get() = ((this as? KeyStatus.Answered)?.answer as? KeyAnswer.Application)?.canReadUplinks == true

private val ConnectionTestState.isSignedIn: Boolean
    get() = failure == null && (link == LinkState.Subscribing || link == LinkState.Connected)
