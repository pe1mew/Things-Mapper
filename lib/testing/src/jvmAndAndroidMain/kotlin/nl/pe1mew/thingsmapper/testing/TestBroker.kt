// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import okhttp3.tls.HeldCertificate

/** A broker for one test, at a free port of this device. */
public interface TestBroker : AutoCloseable {
    public val port: Int

    /** To everybody who listens to [topic]. */
    public fun publish(
        topic: String,
        payload: ByteArray,
    )

    /** Ends all connections; [start] comes back at the same port. */
    public fun stop()

    public fun start()

    override fun close(): Unit = stop()
}

public data class BrokerSettings(
    /** With the certificates that sign it; null without TLS. */
    public val certificate: HeldCertificate? = null,
    /** Everybody may enter without. */
    public val login: Pair<String, String>? = null,
    /** 0 for one that is free. */
    public val port: Int = 0,
)
