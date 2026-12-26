// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The windows of Android that ask the user something. They need an activity, which Android makes anew when the phone
 * turns; whoever has asked waits here for the answer that then comes to the new one.
 */
internal class Questions {
    val open = Question(OpenDocument(), null)

    /** Any type: with one of text Android would add an extension of its own to the name. */
    val save = Question(CreateDocument("application/octet-stream"), null)
    val permissions = Question(RequestMultiplePermissions(), emptyMap())
    private var activity: ComponentActivity? = null

    /** Before the [activity] starts, and always in the same order: so Android knows which answer is whose. */
    fun attach(activity: ComponentActivity) {
        this.activity = activity
        open.attach(activity)
        save.attach(activity)
        permissions.attach(activity)
    }

    fun detach(activity: ComponentActivity) {
        if (this.activity == activity) this.activity = null
    }

    /** Null without an activity in front of the user. */
    fun <T> withActivity(use: (ComponentActivity) -> T): T? = activity?.let(use)

    /** Another app, such as the settings of the phone: the first of the [choices] that this phone has. */
    fun show(vararg choices: Intent) {
        for (choice in choices) if (withActivity { starts(it, choice) } != false) return
    }

    private fun starts(
        activity: ComponentActivity,
        other: Intent,
    ) = try {
        activity.startActivity(other)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

/** One kind of window; [none] is the answer when Android has nothing to show it with. */
internal class Question<I, O>(
    private val contract: ActivityResultContract<I, O>,
    private val none: O,
) {
    private var launcher: ActivityResultLauncher<I>? = null
    private var answer: CompletableDeferred<O>? = null

    fun attach(activity: ComponentActivity) {
        launcher = activity.registerForActivityResult(contract) { answer?.complete(it) }
    }

    suspend fun ask(input: I): O =
        withContext(Dispatchers.Main) {
            // Whoever has asked before gets no answer any more
            answer?.complete(none)
            val waiting = CompletableDeferred<O>()
            answer = waiting
            try {
                launcher?.launch(input) ?: waiting.complete(none)
            } catch (_: ActivityNotFoundException) {
                waiting.complete(none)
            }
            waiting.await()
        }
}
