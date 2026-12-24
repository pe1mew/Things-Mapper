// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** Opens one connection; trying again is up to [ReconnectingLink]. `net` implements it for MQTT (TDS-6.1). */
public interface LinkTransport {
    /**
     * Returns when the server has accepted the login, and throws a [LinkFailure] otherwise. From then on it hands
     * over what arrives to [receive], which never waits.
     */
    public suspend fun open(
        config: LinkConfig,
        secret: Secret,
        receive: (RawMessage) -> Unit,
    ): LinkConnection
}

public interface LinkConnection {
    /** Throws a [LinkFailure] when the server refuses one of the [topics]. */
    public suspend fun subscribe(topics: Set<String>)

    public suspend fun unsubscribe(topics: Set<String>)

    /** Returns when the connection is lost, with the reason. */
    public suspend fun awaitLoss(): LinkError.Transient

    /** Does not fail, also when the connection is lost already. */
    public suspend fun close()
}

public class LinkFailure(
    public val error: LinkError,
) : Exception(error.toString())
