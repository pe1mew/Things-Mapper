// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import nl.pe1mew.thingsmapper.core.InstallationId
import nl.pe1mew.thingsmapper.core.InstallationIdNotice
import nl.pe1mew.thingsmapper.core.InstallationIdStore
import okio.ByteString.Companion.encodeUtf8
import okio.Path.Companion.toPath
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val PURPOSE = "thingsmapper-installation"
private const val FINGERPRINT_BYTES = 16

/**
 * The installation id in the file at [path] (TDS-5.5), which has to lie where no backup comes.
 *
 * [machine] reads the id of this computer, blank when it has none: an id that was made on another
 * one came with a copy and is replaced. Null where the system never copies the file. [report]
 * tells the diagnostics.
 */
public class FileInstallationId(
    path: String,
    private val machine: (() -> String)? = null,
    private val report: (InstallationIdNotice) -> Unit = {},
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : InstallationIdStore {
    private val file = AtomicFile(path.toPath())
    private val lock = Mutex()
    private var known: InstallationId? = null

    override suspend fun get(): InstallationId =
        lock.withLock { known ?: withContext(io) { readOrMake() }.also { known = it } }

    private fun readOrMake(): InstallationId {
        val here = machine?.invoke()?.trim()?.let(::fingerprint)
        if (machine != null && here == null) report(InstallationIdNotice.MachineUnknown)
        val text = file.read()
        val stored = text?.let(::parse)
        val isCopy = here != null && stored?.machine != null && stored.machine != here
        val id = stored?.id?.takeUnless { isCopy } ?: newId()
        // The computer may have got an id of its own after this one was made
        val fingerprint = here ?: stored?.machine
        if (id != stored?.id || fingerprint != stored.machine) file.write(format(Stored(id, fingerprint)))
        if (text != null && id != stored?.id) report(InstallationIdNotice.Renewed(stored?.id, id))
        return id
    }
}

private data class Stored(
    val id: InstallationId,
    val machine: String?,
)

/** Of this program alone, so that the file does not give the id of the computer away. */
private fun fingerprint(machine: String): String? =
    machine
        .ifEmpty { null }
        ?.let {
            PURPOSE
                .encodeUtf8()
                .hmacSha256(it.encodeUtf8())
                .substring(0, FINGERPRINT_BYTES)
                .hex()
        }

@OptIn(ExperimentalUuidApi::class)
private fun newId() = InstallationId(Uuid.random().toString())

private fun format(stored: Stored): String =
    buildJsonObject {
        put("id", stored.id.value)
        stored.machine?.let { put("machine", it) }
        put("created_at", Clock.System.now().toString())
    }.toString()

/** Null when the text holds no id. */
private fun parse(text: String): Stored? =
    try {
        val json = Json.parseToJsonElement(text).jsonObject
        val id = json["id"]?.jsonPrimitive?.contentOrNull?.ifBlank { null }
        id?.let { Stored(InstallationId(it), json["machine"]?.jsonPrimitive?.contentOrNull) }
    } catch (_: IllegalArgumentException) {
        null
    }
