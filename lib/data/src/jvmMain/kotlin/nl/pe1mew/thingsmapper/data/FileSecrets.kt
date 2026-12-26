// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SecretStore

/**
 * The secrets as plain text in the file at [path], which only the user of this computer can read: for a computer
 * without a keyring (TDS-5.4).
 */
public class FileSecrets(
    path: String,
    io: CoroutineDispatcher = Dispatchers.IO,
) : SecretStore {
    private val file = SecretsFile(path, io)

    override suspend fun put(
        ref: SecretRef,
        value: Secret,
    ): Unit = file.put(ref, value.reveal())

    override suspend fun get(ref: SecretRef): Secret? = file.get(ref)?.let(::Secret)

    override suspend fun delete(ref: SecretRef): Unit = file.delete(ref)
}
