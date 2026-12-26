// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import nl.pe1mew.thingsmapper.core.SecretRef
import okio.IOException
import okio.Path.Companion.toPath

/** A text for each secret in the file at [path]: the secret itself, or what a key of the system made of it. */
internal class SecretsFile(
    path: String,
    private val io: CoroutineDispatcher,
) {
    private val file = AtomicFile(path.toPath())
    private val lock = Mutex()

    suspend fun put(
        ref: SecretRef,
        text: String,
    ) = change { it + (ref.value to text) }

    suspend fun get(ref: SecretRef): String? = lock.withLock { withContext(io) { read()[ref.value] } }

    suspend fun delete(ref: SecretRef) = change { it - ref.value }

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
