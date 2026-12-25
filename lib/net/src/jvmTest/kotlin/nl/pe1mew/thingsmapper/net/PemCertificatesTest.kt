// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import okhttp3.tls.HeldCertificate
import kotlin.test.Test
import kotlin.test.assertEquals

class PemCertificatesTest {
    private fun certificate(name: String) = HeldCertificate.Builder().commonName(name).build()

    @Test
    fun namesTheOwnersOfAllCertificates() {
        val one = certificate("Lab one")
        val two = certificate("Lab two")
        val subjects = PemCertificates().subjects("${one.certificatePem()}\n${two.certificatePem()}")
        assertEquals(listOf("CN=Lab one", "CN=Lab two"), subjects)
    }

    @Test
    fun whatIsNoCertificateHasNoOwner() {
        val broken = "-----BEGIN CERTIFICATE-----\nAAAA\n-----END CERTIFICATE-----"
        for (text in listOf("", "text", broken)) assertEquals(emptyList(), PemCertificates().subjects(text), text)
    }
}
