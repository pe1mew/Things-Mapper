// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.io.encoding.Base64

/** A header of the custom endpoint; its value is kept as a secret (REQ-F-170). */
public data class HeaderSpec(
    val name: String,
    val valueRef: SecretRef,
)

/** The custom endpoint as it is stored: where its secrets are, not what they say (FDS-10.4). */
public data class CustomEndpointConfig(
    val url: SecretRef,
    val format: PayloadFormat,
    val auth: EndpointAuth,
    val credentials: SecretRef,
    val headers: List<HeaderSpec>,
    val insecureAcknowledged: Boolean,
)

/** The custom endpoint as the user gives it. */
public data class EndpointInput(
    val url: Secret,
    val auth: EndpointAuth = EndpointAuth.NONE,
    /** The token, or `user:password`. */
    val credentials: Secret? = null,
    /** A value may contain `{experiment}`. */
    val headers: List<HttpHeader> = emptyList(),
    /** The user accepts a connection without encryption. */
    val insecureAcknowledged: Boolean = false,
)

public enum class EndpointProblem {
    /** No `http` or `https` address, or one with a user name in it. */
    URL,
    NOT_ENCRYPTED,
    CREDENTIALS,

    /** No name for a header, a name that stands there twice, or one that the app sets itself. */
    HEADER_NAME,

    /** A line break or another character that no header can carry. */
    HEADER_VALUE,
}

/** The address and the secrets of the custom endpoint; it knows no service by name (REQ-C-013). */
public class CustomEndpoint(
    private val settings: SettingsStore,
    private val secrets: SecretStore,
) {
    public val config: CustomEndpointConfig
        get() =
            CustomEndpointConfig(
                url = urlRef,
                format = settings.observe(UploadSettings.customFormat).value,
                auth = settings.observe(UploadSettings.auth).value,
                credentials = credentialsRef,
                headers =
                    settings
                        .observe(UploadSettings.headers)
                        .value
                        .split(',')
                        .filter { it.isNotEmpty() }
                        .map { HeaderSpec(it, valueRef(it)) },
                insecureAcknowledged = settings.observe(UploadSettings.insecureAcknowledged).value,
            )

    /** Null while there is no address, or while a secret cannot be read: then nothing is sent. */
    public suspend fun read(): TargetConfig? {
        val config = config
        val url = secrets.get(config.url)?.takeIf { it.reveal().isAllowed(config.insecureAcknowledged) }
        val headers = config.headers.map { spec -> secrets.get(spec.valueRef)?.let { HttpHeader(spec.name, it) } }
        val credentials = secrets.get(config.credentials).takeIf { config.auth != EndpointAuth.NONE }
        val isComplete = null !in headers && (config.auth == EndpointAuth.NONE || credentials != null)
        return url?.takeIf { isComplete }?.let {
            TargetConfig(it, listOfNotNull(credentials?.toHeader(config.auth)) + headers.filterNotNull())
        }
    }

    /** What is wrong with an [input]; empty when it can be saved. */
    public fun problems(input: EndpointInput): Set<EndpointProblem> =
        buildSet {
            val url = input.url.reveal()
            when {
                !address.matches(url) -> add(EndpointProblem.URL)
                !url.isAllowed(input.insecureAcknowledged) -> add(EndpointProblem.NOT_ENCRYPTED)
            }
            val credentials = input.credentials?.reveal().orEmpty()
            val isUsable =
                when (input.auth) {
                    EndpointAuth.NONE -> true
                    EndpointAuth.BEARER -> credentials.isNotEmpty() && credentials.all { it in printable && it != ' ' }
                    EndpointAuth.BASIC -> ':' in credentials
                }
            if (!isUsable) add(EndpointProblem.CREDENTIALS)
            val names = input.headers.map { it.name.lowercase() }
            val taken = if (input.auth == EndpointAuth.NONE) reserved else reserved + "authorization"
            if (names.any { it in taken || !headerName.matches(it) } || names.toSet().size < names.size) {
                add(EndpointProblem.HEADER_NAME)
            }
            if (input.headers.any { header -> header.value.reveal().any { it !in printable } }) {
                add(EndpointProblem.HEADER_VALUE)
            }
        }

    /** Stores an [input] without problems. The workers have to know of it: [UploadWorkers.retryNow]. */
    public suspend fun save(input: EndpointInput) {
        val problems = problems(input)
        require(problems.isEmpty()) { "The endpoint has problems: $problems" }
        val old = config.headers
        secrets.put(urlRef, input.url)
        input.credentials?.takeIf { input.auth != EndpointAuth.NONE }?.let { secrets.put(credentialsRef, it) }
            ?: secrets.delete(credentialsRef)
        input.headers.forEach { secrets.put(valueRef(it.name), it.value) }
        settings.set(UploadSettings.auth, input.auth)
        settings.set(UploadSettings.headers, input.headers.joinToString(",") { it.name })
        settings.set(UploadSettings.insecureAcknowledged, input.insecureAcknowledged)
        (old - config.headers.toSet()).map { it.valueRef }.minus(config.headers.map { it.valueRef }.toSet()).forEach {
            secrets.delete(it)
        }
    }

    private companion object {
        val urlRef = SecretRef("upload.custom.url")
        val credentialsRef = SecretRef("upload.custom.credentials")
        val address = Regex("https?://[^/?#@\\s]+([/?#]\\S*)?", RegexOption.IGNORE_CASE)
        val headerName = Regex("[a-z0-9!#$%&'*+.^_`|~-]+")
        val printable = ' '..'~'

        /** Set by the app, or part of the connection itself. */
        val reserved =
            setOf("host", "connection", "content-type", "content-length", "transfer-encoding", "user-agent", "accept")

        fun valueRef(header: String) = SecretRef("upload.custom.header.${header.lowercase()}")

        fun String.isAllowed(insecure: Boolean) = insecure || startsWith("https://", ignoreCase = true)

        fun Secret.toHeader(auth: EndpointAuth) =
            HttpHeader(
                "Authorization",
                Secret(
                    if (auth == EndpointAuth.BASIC) {
                        "Basic ${Base64.encode(reveal().encodeToByteArray())}"
                    } else {
                        "Bearer ${reveal()}"
                    },
                ),
            )
    }
}

/**
 * The headers for a measurement of [session]: `{experiment}` becomes the name of its experiment, or
 * nothing. A header carries plain ASCII only, so other characters of the name are written as in a URL.
 */
public fun TargetConfig.headersFor(session: Session): List<HttpHeader> {
    val experiment = session.experimentName.orEmpty().toHeaderText()
    return headers.map {
        it.copy(
            value =
                Secret(
                    it.value
                        .reveal()
                        .replace("{experiment}", experiment)
                        .trim(),
                ),
        )
    }
}

private const val HEX = 16
private const val BYTE = 0xFF

private fun String.toHeaderText(): String =
    encodeToByteArray().joinToString("") { byte ->
        val code = byte.toInt() and BYTE
        if (code in ' '.code..'~'.code) {
            code.toChar().toString()
        } else {
            "%" + code.toString(HEX).uppercase().padStart(2, '0')
        }
    }
