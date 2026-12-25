// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private val json = Json { prettyPrint = true }

/** For `messages.json`; their secrets are out already. */
internal fun Diagnostics.messagesText(): String {
    val last = messages().map { entry(it.at, it.text, "topic" to it.topic) }
    val unreadable = samples.value.map { entry(it.at, it.text, "reason" to it.reason.name) }
    val all = JsonObject(mapOf("last" to JsonArray(last), "unreadable" to JsonArray(unreadable)))
    return json.encodeToString(JsonObject.serializer(), all) + "\n"
}

private fun entry(
    at: EpochNanos,
    text: String,
    more: Pair<String, String?>,
) = JsonObject(
    mapOf(
        "at" to JsonPrimitive(Rfc3339.format(at)),
        more.first to (more.second?.let(::JsonPrimitive) ?: JsonNull),
        "text" to JsonPrimitive(text),
    ),
)
