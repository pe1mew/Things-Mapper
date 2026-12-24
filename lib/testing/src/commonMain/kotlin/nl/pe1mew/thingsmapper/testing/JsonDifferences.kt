// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/** What differs between two JSON texts, by path; 30 and 30.0 are the same number, and the order does not count. */
public fun jsonDifferences(
    expected: String,
    actual: String,
): List<String> = differences(Json.parseToJsonElement(expected), Json.parseToJsonElement(actual), "")

private fun differences(
    expected: JsonElement?,
    actual: JsonElement?,
    path: String,
): List<String> =
    when {
        expected is JsonObject && actual is JsonObject -> {
            (expected.keys + actual.keys).flatMap { differences(expected[it], actual[it], "$path.$it") }
        }

        expected is JsonArray && actual is JsonArray && expected.size == actual.size -> {
            expected.indices.flatMap { differences(expected[it], actual[it], "$path[$it]") }
        }

        expected is JsonPrimitive && actual is JsonPrimitive && expected.isSameAs(actual) -> {
            emptyList()
        }

        else -> {
            listOf("$path: $expected, but it is $actual")
        }
    }

private fun JsonPrimitive.isSameAs(other: JsonPrimitive): Boolean {
    val bothWhole = longOrNull != null && other.longOrNull != null
    val bothNumbers = !isString && !other.isString && doubleOrNull != null
    // Nanoseconds do not fit in a floating-point number
    return this == other || (bothNumbers && !bothWhole && doubleOrNull == other.doubleOrNull)
}
