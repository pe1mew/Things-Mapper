// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.ProfileLinking
import nl.pe1mew.thingsmapper.core.certificatesIn

/** The certificate authority of a private server, from a file of the user (FDS-1.1). */
@Stable
internal class AuthorityFile(
    private val form: ProfileForm,
    private val linking: ProfileLinking,
    private val files: UserFiles?,
    private val scope: CoroutineScope,
) {
    private var isRefused by mutableStateOf(false)
    private val subjects by derivedStateOf {
        form.profile.caCertificate
            ?.let(linking::subjects)
            .orEmpty()
    }

    val state: AuthorityState get() = AuthorityState(files != null, subjects, isRefused)

    fun choose() {
        scope.launch {
            val file = files?.open() ?: return@launch
            val certificates = file.text?.let(::certificatesIn)?.takeIf { linking.subjects(it).isNotEmpty() }
            isRefused = certificates == null
            if (certificates != null) form.change { it.copy(caCertificate = certificates) }
        }
    }
}

internal data class AuthorityState(
    val canChoose: Boolean = false,
    /** Of the certificates in use. */
    val subjects: List<String> = emptyList(),
    /** The file that was chosen last holds none. */
    val isRefused: Boolean = false,
)
