// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** A message as it comes from a network server. */
public class RawMessage(
    /** Null from a proxy. */
    public val topic: String?,
    public val payload: ByteArray,
    public val receivedAt: EpochNanos,
)

public data class LinkConfig(
    val host: String,
    val port: Int,
    val tls: Boolean,
    val topics: List<String>,
    val username: String? = null,
    /** PEM text of a certificate authority of the user. */
    val caCertificate: String? = null,
)

/** The states of FDS §5.2. */
public sealed interface LinkState {
    public data object Disconnected : LinkState

    public data object Connecting : LinkState

    public data object Subscribing : LinkState

    public data object Connected : LinkState

    /** Tries again by itself. */
    public data class Backoff(
        val error: LinkError.Transient,
    ) : LinkState

    /** Ends the session with an error. */
    public data class Failed(
        val error: LinkError.Terminal,
    ) : LinkState
}

public sealed interface LinkError {
    public sealed interface Transient : LinkError

    public sealed interface Terminal : LinkError

    public data class Transport(
        val message: String,
    ) : Transient

    /** Transient, because a wrong clock on a Raspberry Pi has the same effect (FDS-3.1). */
    public data class Certificate(
        val subject: String,
        val issuer: String,
    ) : Transient

    public data object NotAuthorised : Terminal

    public data object SubscriptionRefused : Terminal

    /** A proxy that has never answered in this session (FDS-3.6). */
    public data object NoAnswer : Terminal
}

/** The connection of a session to a network server or a proxy. */
public interface LinkPort {
    public val state: StateFlow<LinkState>

    /** Of one session. It completes after [disconnect], when all that has arrived is handed over. */
    public val messages: Flow<RawMessage>

    /** Keeps trying by itself until [disconnect], except after a [LinkState.Failed]. */
    public suspend fun connect(
        config: LinkConfig,
        secret: Secret,
    )

    public suspend fun disconnect()
}
