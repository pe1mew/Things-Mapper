// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.core.Log
import nl.pe1mew.thingsmapper.core.LogLevel
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SecretStore

/** The secrets in the [keyring], and in the [file] while there is none or it does not work (TDS-5.4). */
internal class DesktopSecrets(
    private val keyring: Keyring?,
    private val file: SecretStore,
    private val log: Log,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : SecretStore {
    /** Then the app warns once that secrets are plain text in a file. */
    val hasKeyring: Boolean = keyring != null

    override suspend fun put(
        ref: SecretRef,
        value: Secret,
    ) {
        val isKept = tryKeyring { it.put(ref, value) } != null
        if (isKept) file.delete(ref) else file.put(ref, value)
    }

    /** The file first: something is there only when the keyring did not take it, so it is the newest. */
    override suspend fun get(ref: SecretRef): Secret? = file.get(ref) ?: tryKeyring { it.get(ref) }

    override suspend fun delete(ref: SecretRef) {
        file.delete(ref)
        tryKeyring { it.delete(ref) }
    }

    private suspend fun <T : Any> tryKeyring(action: (Keyring) -> T?): T? =
        keyring?.let {
            withContext(io) {
                try {
                    action(it)
                } catch (e: KeyringException) {
                    log.log(LogLevel.WARN, "secrets", e) { "the keyring does not work" }
                    null
                }
            }
        }
}
