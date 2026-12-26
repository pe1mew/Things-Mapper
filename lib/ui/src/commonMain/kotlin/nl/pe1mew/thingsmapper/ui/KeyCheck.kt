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
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.KeyAnswer
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileLinking
import kotlin.time.Duration.Companion.milliseconds

/** What the line under the key tells. */
internal sealed interface KeyStatus {
    val host: String

    data class Asking(
        override val host: String,
    ) : KeyStatus

    data class Answered(
        override val host: String,
        val answer: KeyAnswer,
    ) : KeyStatus

    /** The address was typed by hand: the key goes there only when the user says so. */
    data class MayAsk(
        override val host: String,
    ) : KeyStatus
}

/**
 * Looks up what a pasted key is for and fills in the rest (FDS-1.2). The key goes to a server that the user chose from
 * the list, or to the one that was there before the key; never by itself to an address that is still being typed.
 */
@Stable
internal class KeyCheck(
    private val form: ProfileForm,
    private val linking: ProfileLinking,
    private val scope: CoroutineScope,
) {
    var status: KeyStatus? by mutableStateOf(null)
        private set

    private var question: Job? = null

    private val host get() =
        form.texts[ProfileField.HOST]
            ?.text
            .toString()
            .trim()
    val presets = form.spec[ProfileField.HOST]?.presets.orEmpty()

    init {
        if (linking.knowsKeys(form.spec.type)) {
            scope.launch {
                snapshotFlow { form.key }.drop(1).collectLatest {
                    forget()
                    // Until a typed key or a paste in parts has come to rest
                    delay(REST)
                    ask()
                }
            }
            scope.launch {
                snapshotFlow { host }.drop(1).collectLatest { host ->
                    forget()
                    if (host in presets) {
                        ask()
                    } else if (canAsk) {
                        status = KeyStatus.MayAsk(host)
                    }
                }
            }
        }
    }

    /** Only a key that looks like one (FDS-1.2), and only when it is clear whom to ask. */
    private val canAsk
        get() = form.key.reveal().isNotEmpty() && NEEDED.none { it in form.problems }

    fun ask() {
        if (!canAsk) return
        val host = host
        question?.cancel()
        status = KeyStatus.Asking(host)
        question =
            scope.launch {
                val answer = linking.ask(form.spec.type, host, form.key)
                // Whoever waits for the answer finds the form filled in
                if (answer is KeyAnswer.Application) form.fill(answer.fields)
                status = KeyStatus.Answered(host, answer)
            }
    }

    private fun forget() {
        question?.cancel()
        status = null
    }

    private companion object {
        val REST = 400.milliseconds
        val NEEDED = listOf(ProfileField.HOST, ProfileField.SECRET)
    }
}
