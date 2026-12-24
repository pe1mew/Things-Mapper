// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import okhttp3.tls.HeldCertificate

/** A broker for one test, at a free port of this device. */
interface TestBroker : AutoCloseable {
    val port: Int

    /** To everybody who listens to [topic]. */
    fun publish(
        topic: String,
        payload: ByteArray,
    )

    /** Ends all connections; [start] comes back at the same port. */
    fun stop()

    fun start()

    override fun close() = stop()
}

data class BrokerSettings(
    /** With the certificates that sign it; null without TLS. */
    val certificate: HeldCertificate? = null,
    /** Everybody may enter without. */
    val login: Pair<String, String>? = null,
)
