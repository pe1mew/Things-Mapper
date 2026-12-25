// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** What a network server says of a key (FDS-1.2). */
public sealed interface KeyAnswer {
    public data class Application(
        /** The fields of the form that the answer fills, the id of the application first of all. */
        val fields: Map<ProfileField, String>,
        val canReadUplinks: Boolean,
    ) : KeyAnswer

    /** The key belongs to a user, a gateway or an organisation. */
    public data object OtherOwner : KeyAnswer

    public data object Expired : KeyAnswer

    /** Not known on this server; it may be on another one. */
    public data object Unknown : KeyAnswer

    /** Nothing, or nothing that can be understood. */
    public data object NoAnswer : KeyAnswer
}

/** Asks a network server which application a key belongs to (ADR-0011 D1). */
public fun interface KeyLookup {
    /** Sends the [key] to this [host] and to no other. */
    public suspend fun ask(
        host: String,
        key: Secret,
    ): KeyAnswer
}
