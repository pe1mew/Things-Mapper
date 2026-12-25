// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Reads the messages of one kind of network server (TDS-4.4). */
public interface UplinkAdapter {
    public val type: NetworkServerType

    /** What to subscribe to for the nodes of the [profile]. */
    public fun topics(profile: Profile): List<String>

    /** Id or EUI of the node, from the topic or else from the payload; null when neither names one. */
    public fun deviceOf(raw: RawMessage): String?

    /** False for a node that the [profile] does not map; needed with wildcards and proxies. */
    public fun accepts(
        profile: Profile,
        device: String,
    ): Boolean = profile.allNodes || profile.deviceIds.any { it.equals(device, ignoreCase = true) }

    public fun parse(
        raw: RawMessage,
        profile: Profile,
    ): ParseResult
}

public sealed interface ParseResult {
    public data class Parsed(
        val uplink: ParsedUplink,
        /** Paths of optional values that could not be read and are absent from [uplink]. */
        val malformed: List<String> = emptyList(),
    ) : ParseResult

    /** Counted, but no measurement. */
    public data class Ignored(
        val reason: IgnoreReason,
    ) : ParseResult

    public data class Error(
        val reason: ParseError,
        /** The start of the message, without secrets (FDS-3.4). */
        val sample: String,
    ) : ParseResult
}

public enum class IgnoreReason {
    /** Sent from the console of the network server, not by a node. */
    SIMULATED,

    /** Another event of a node, such as a join. */
    NO_UPLINK,
}

public enum class ParseError {
    NOT_JSON,

    /** JSON, but not a message of this network server. */
    NO_DEVICE,
    CHIRPSTACK_V3,

    /** More than a network server ever sends for an uplink; not read at all. */
    TOO_LARGE,
}

/** Finds the adapter of a profile; filled from the interfaces of the build (ADR-0014). */
public class AdapterRegistry(
    adapters: Collection<UplinkAdapter>,
) {
    private val byType = adapters.associateBy { it.type }

    init {
        require(byType.size == adapters.size) { "two adapters for the same type of network server" }
    }

    public operator fun get(type: NetworkServerType): UplinkAdapter? = byType[type]
}

/** The payload as a JSON object; null when it is something else. */
public fun RawMessage.jsonObject(): JsonObject? =
    try {
        jsonObject(payload.decodeToString(throwOnInvalidSequence = true))
    } catch (_: CharacterCodingException) {
        null
    }

/** The [text] as a JSON object; null when it is something else. */
public fun jsonObject(text: String): JsonObject? =
    try {
        Json.parseToJsonElement(text) as? JsonObject
    } catch (_: SerializationException) {
        null
    }

/** An error with a sample of this message. */
public fun RawMessage.error(reason: ParseError): ParseResult.Error =
    ParseResult.Error(reason, Redaction.json(payload.decodeToString()).take(SAMPLE_LENGTH))

private const val SAMPLE_LENGTH = 4096
