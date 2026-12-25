// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import nl.pe1mew.thingsmapper.core.CertificateReader
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.Socket
import java.security.KeyStore
import java.security.Provider
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.ManagerFactoryParameters
import javax.net.ssl.SSLEngine
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.TrustManagerFactorySpi
import javax.net.ssl.X509ExtendedTrustManager

/** Whom to believe (REQ-NF-020): the platform, the list of the system, and the authority of a profile. */
internal class Certificates(
    /** On Linux the runtime brings a list of its own and does not read that of the system. */
    private val systemAuthorities: File?,
) {
    /** With an unreadable [authority] of the profile the platform decides, and refuses what it does not know. */
    fun trust(authority: String?): RecordingTrust {
        val more = system() + authority?.let { certificatesOf(it.encodeToByteArray()) }.orEmpty()
        val platform = trustManager(null)
        if (more.isEmpty()) return RecordingTrust(platform)
        val all = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null) }
        (platform.acceptedIssuers.asList() + more).forEachIndexed { i, one -> all.setCertificateEntry("$i", one) }
        return RecordingTrust(trustManager(all))
    }

    private fun system(): List<X509Certificate> =
        try {
            systemAuthorities
                ?.takeIf { it.canRead() }
                ?.readBytes()
                ?.let(::certificatesOf)
                .orEmpty()
        } catch (_: IOException) {
            emptyList()
        }

    private fun trustManager(store: KeyStore?): X509ExtendedTrustManager =
        TrustManagerFactory
            .getInstance(TrustManagerFactory.getDefaultAlgorithm())
            .apply { init(store) }
            .trustManagers
            .filterIsInstance<X509ExtendedTrustManager>()
            .first()
}

/** Tells the user which certificates a file holds. */
public class PemCertificates : CertificateReader {
    override fun subjects(pem: String): List<String> =
        certificatesOf(pem.encodeToByteArray()).map { it.subjectX500Principal.name }
}

private fun certificatesOf(pem: ByteArray): List<X509Certificate> =
    try {
        CertificateFactory
            .getInstance("X.509")
            .generateCertificates(ByteArrayInputStream(pem))
            .filterIsInstance<X509Certificate>()
    } catch (_: CertificateException) {
        emptyList()
    }

/** Decides as [platform] does, and remembers the certificate it did not accept, to show it to the user. */
internal class RecordingTrust(
    private val platform: X509ExtendedTrustManager,
) : X509ExtendedTrustManager() {
    @Volatile
    var rejected: X509Certificate? = null
        private set

    val factory: TrustManagerFactory = Factory(this)

    override fun checkServerTrusted(
        chain: Array<X509Certificate>,
        authType: String,
        engine: SSLEngine,
    ) = recording(chain) { platform.checkServerTrusted(chain, authType, engine) }

    override fun checkServerTrusted(
        chain: Array<X509Certificate>,
        authType: String,
        socket: Socket,
    ) = recording(chain) { platform.checkServerTrusted(chain, authType, socket) }

    override fun checkServerTrusted(
        chain: Array<X509Certificate>,
        authType: String,
    ) = recording(chain) { platform.checkServerTrusted(chain, authType) }

    private fun recording(
        chain: Array<X509Certificate>,
        check: () -> Unit,
    ) {
        try {
            check()
        } catch (e: CertificateException) {
            rejected = chain.firstOrNull()
            throw e
        }
    }

    override fun checkClientTrusted(
        chain: Array<X509Certificate>,
        authType: String,
        engine: SSLEngine,
    ) = throw CertificateException("no server")

    override fun checkClientTrusted(
        chain: Array<X509Certificate>,
        authType: String,
        socket: Socket,
    ) = throw CertificateException("no server")

    override fun checkClientTrusted(
        chain: Array<X509Certificate>,
        authType: String,
    ) = throw CertificateException("no server")

    override fun getAcceptedIssuers(): Array<X509Certificate> = platform.acceptedIssuers

    @Suppress("DEPRECATION") // Android 8 does not have the newer constructor of Provider
    private class Factory(
        trust: TrustManager,
    ) : TrustManagerFactory(Spi(trust), object : Provider("ThingsMapper", 1.0, "") {}, "ThingsMapper")

    private class Spi(
        private val trust: TrustManager,
    ) : TrustManagerFactorySpi() {
        override fun engineInit(store: KeyStore?) = Unit

        override fun engineInit(parameters: ManagerFactoryParameters?) = Unit

        override fun engineGetTrustManagers() = arrayOf(trust)
    }
}
