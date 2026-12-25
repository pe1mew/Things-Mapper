// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SecretStore
import okio.IOException
import okio.Path.Companion.toPath

/**
 * The secrets as plain text in the file at [path], which only the user of this computer can read: for a computer
 * without a keyring (TDS-5.4).
 */
public class FileSecrets(
    path: String,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : SecretStore {
    private val file = AtomicFile(path.toPath())
    private val lock = Mutex()

    override suspend fun put(
        ref: SecretRef,
        value: Secret,
    ): Unit = change { it + (ref.value to value.reveal()) }

    override suspend fun get(ref: SecretRef): Secret? =
        lock.withLock { withContext(io) { read()[ref.value]?.let(::Secret) } }

    override suspend fun delete(ref: SecretRef): Unit = change { it - ref.value }

    private suspend fun change(change: (Map<String, String>) -> Map<String, String>) =
        lock.withLock {
            withContext(io) {
                val before = read()
                val after = change(before)
                if (after != before) file.write(JsonObject(after.mapValues { JsonPrimitive(it.value) }).toString())
            }
        }

    /** A file that cannot be read holds no secret: the app asks for them again. */
    private fun read(): Map<String, String> =
        try {
            Json
                .parseToJsonElement(file.read() ?: "{}")
                .jsonObject
                .mapValues { it.value.jsonPrimitive.content }
        } catch (_: IllegalArgumentException) {
            emptyMap()
        } catch (_: IOException) {
            emptyMap()
        }
}
