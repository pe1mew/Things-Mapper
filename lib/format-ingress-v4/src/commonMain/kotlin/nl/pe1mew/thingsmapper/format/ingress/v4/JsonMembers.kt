// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.ingress.v4

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The members of a JSON object that are known. A server in Go refuses the whole message for one value of
 * the wrong type, so what does not fit is left out like what is not known.
 */
public class JsonMembers {
    private val members = linkedMapOf<String, JsonElement>()

    public fun text(
        name: String,
        value: String?,
    ) {
        if (!value.isNullOrEmpty()) members[name] = JsonPrimitive(value)
    }

    public fun integer(
        name: String,
        value: Long?,
        range: LongRange = 0..Long.MAX_VALUE,
    ) {
        if (value != null && value in range) members[name] = JsonPrimitive(value)
    }

    /** JSON has no NaN and no infinity. */
    public fun number(
        name: String,
        value: Double?,
    ) {
        if (value != null && value.isFinite()) members[name] = JsonPrimitive(value)
    }

    public fun element(
        name: String,
        value: JsonElement,
    ) {
        members[name] = value
    }

    /** Left out when it is empty. */
    public fun child(
        name: String,
        fill: JsonMembers.() -> Unit,
    ) {
        jsonOf(fill).takeIf { it.isNotEmpty() }?.let { members[name] = it }
    }

    internal fun toJson() = JsonObject(members)
}

public fun jsonOf(fill: JsonMembers.() -> Unit): JsonObject = JsonMembers().apply(fill).toJson()
