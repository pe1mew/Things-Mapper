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
    /** The user has accepted that others can read along; without it nothing connects without TLS. */
    val insecureAcknowledged: Boolean = false,
)

/** The states of FDS §5.2. */
public sealed interface LinkState {
    public data object Disconnected : LinkState

    public data object Connecting : LinkState

    public data object Subscribing : LinkState

    public data object Connected : LinkState

    /** Waits and then tries again by itself. */
    public data class Backoff(
        val error: LinkError.Transient,
        /** How many times in a row it has failed. */
        val attempt: Int = 1,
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
        val problem: TransportProblem,
        /** For the diagnostics. */
        val message: String,
    ) : Transient

    /** Transient, because a wrong clock on a Raspberry Pi has the same effect (FDS-3.1). */
    public data class Certificate(
        val subject: String,
        val issuer: String,
    ) : Transient

    public data object NotAuthorised : Terminal

    public data object SubscriptionRefused : Terminal

    /** Without TLS, and the user has not accepted that (REQ-NF-020). */
    public data object PlaintextNotAcknowledged : Terminal

    /** A proxy that has never answered in this session (FDS-3.6). */
    public data object NoAnswer : Terminal
}

/** The step of a connection that failed (FDS-1.4). */
public enum class TransportProblem {
    HOST_NOT_FOUND,

    /** Nothing listens there, or no network leads there. */
    UNREACHABLE,
    TIMEOUT,

    /** No secure connection, for another reason than the certificate. */
    TLS,

    /** The server answered that it cannot serve now. */
    SERVER_UNAVAILABLE,

    /** The connection was there and is lost. */
    LOST,
}

/** The connection of a session to a network server or a proxy. */
public interface LinkPort {
    public val state: StateFlow<LinkState>

    /** Of one session. It completes after [disconnect], when all that has arrived is handed over. */
    public val messages: Flow<RawMessage>

    /** Keeps connected, and returns after [disconnect] or a [LinkState.Failed]. Cancelling it closes the connection. */
    public suspend fun connect(
        config: LinkConfig,
        secret: Secret,
    )

    /** Listens to these [topics] from now on, instead of those before (FDS-1.1). */
    public fun changeTopics(topics: List<String>)

    public suspend fun disconnect()
}
