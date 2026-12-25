// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Reads the members of a JSON object the lenient way of FDS-3.2: an absent member is null, and so is
 * one with a value of the wrong kind, whose path is then added to [malformed].
 *
 * Numbers may stand in strings, as the JSON form of protobuf writes 64-bit integers.
 */
public class JsonFields private constructor(
    private val json: JsonObject,
    private val path: String,
    private val problems: MutableList<String>,
) {
    public constructor(json: JsonObject) : this(json, "", mutableListOf())

    /** Paths of the values that could not be read, for the whole message. */
    public val malformed: List<String> get() = problems

    public operator fun contains(name: String): Boolean = element(name) != null

    /** Of all members, also of those with JSON's own `null`. */
    public val names: Set<String> get() = json.keys

    /** The value of a member as it is; null also stands for JSON's own `null`. */
    public fun element(name: String): JsonElement? = json[name]?.takeUnless { it is JsonNull }

    /** An absent object reads as an empty one. */
    public fun child(name: String): JsonFields {
        val value = element(name)
        if (value != null && value !is JsonObject) problems += path + name
        return JsonFields(value as? JsonObject ?: empty, "$path$name.", problems)
    }

    public fun children(name: String): List<JsonFields> {
        val value = element(name)
        if (value != null && value !is JsonArray) problems += path + name
        return (value as? JsonArray).orEmpty().mapIndexedNotNull { index, item ->
            val place = "$path$name[$index]"
            if (item !is JsonObject) problems += place
            (item as? JsonObject)?.let { JsonFields(it, "$place.", problems) }
        }
    }

    /**
     * Reads a string, number or boolean by its text with [convert], which returns null for what it
     * cannot read. An empty string counts as absent.
     */
    public fun <T : Any> value(
        name: String,
        convert: (String) -> T?,
    ): T? {
        val value = element(name)
        val text = (value as? JsonPrimitive)?.content
        if (value == null || text?.isEmpty() == true) return null
        val result = text?.let(convert)
        if (result == null) problems += path + name
        return result
    }

    public fun text(name: String): String? = value(name) { it }

    public fun long(name: String): Long? = value(name, String::toLongOrNull)

    public fun int(name: String): Int? = value(name, String::toIntOrNull)

    public fun double(name: String): Double? = value(name) { it.toDoubleOrNull()?.takeIf(Double::isFinite) }

    public fun isTrue(name: String): Boolean = value(name, String::toBooleanStrictOrNull) ?: false

    private companion object {
        val empty = JsonObject(emptyMap())
    }
}

public fun JsonFields.time(name: String): EpochNanos? = value(name, Rfc3339::parse)

public fun JsonFields.eui(name: String): Eui? = value(name, Eui::parse)
