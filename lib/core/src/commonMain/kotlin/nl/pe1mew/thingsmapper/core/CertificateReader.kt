// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** Reads the certificates that a user chooses; each platform has its own way. */
public fun interface CertificateReader {
    /** Whose certificates [pem] holds; empty when none of them can be read. */
    public fun subjects(pem: String): List<String>
}

private val certificate = Regex("-----BEGIN CERTIFICATE-----[A-Za-z0-9+/=\\s]+-----END CERTIFICATE-----")

/**
 * The certificates in a PEM [text] and nothing else of it, or null without any: a file often holds the private key as
 * well, which must not come into a profile, because an export carries the certificate along.
 */
public fun certificatesIn(text: String): String? =
    certificate.findAll(text).joinToString("\n") { it.value }.ifEmpty { null }
