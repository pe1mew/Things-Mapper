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
) {
    /** What is wrong with it; empty when it can be used. */
    public fun problems(): Set<EndpointProblem> =
        buildSet {
            val address = url.reveal()
            when {
                !addressForm.matches(address) -> add(EndpointProblem.URL)
                !address.isAllowed(insecureAcknowledged) -> add(EndpointProblem.NOT_ENCRYPTED)
            }
            val given = credentials?.reveal().orEmpty()
            val isUsable =
                when (auth) {
                    EndpointAuth.NONE -> true
                    EndpointAuth.BEARER -> given.isNotEmpty() && given.all { it in printable && it != ' ' }
                    EndpointAuth.BASIC -> ':' in given
                }
            if (!isUsable) add(EndpointProblem.CREDENTIALS)
            val names = headers.map { it.name.lowercase() }
            val taken = if (auth == EndpointAuth.NONE) reserved else reserved + "authorization"
            if (names.any { it in taken || !headerName.matches(it) } || names.toSet().size < names.size) {
                add(EndpointProblem.HEADER_NAME)
            }
            if (headers.any { header -> header.value.reveal().any { it !in printable } }) {
                add(EndpointProblem.HEADER_VALUE)
            }
        }

    /** Sets the endpoint in [values], as [CustomEndpoint.save] would store it. */
    public fun fix(values: FixedValues) {
        require(problems().isEmpty()) { "The endpoint has problems: ${problems()}" }
        values[urlRef] = url
        credentials?.takeIf { auth != EndpointAuth.NONE }?.let { values[credentialsRef] = it }
        headers.forEach { values[valueRef(it.name)] = it.value }
        values[UploadSettings.auth] = auth
        values[UploadSettings.headers] = headers.joinToString(",") { it.name }
        values[UploadSettings.insecureAcknowledged] = insecureAcknowledged
    }
}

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

    /** The provisioning file sets it, and the user cannot change it. */
    public val isFixed: Boolean get() = settings.isFixed(UploadSettings.auth)

    /** What the user has given, to change it. A secret that cannot be read, or was never given, is empty. */
    public suspend fun input(): EndpointInput {
        val config = config
        val given = { secret: Secret? -> secret ?: Secret("") }
        return EndpointInput(
            url = given(secrets.get(config.url)),
            auth = config.auth,
            credentials = secrets.get(config.credentials).takeIf { config.auth != EndpointAuth.NONE },
            headers = config.headers.map { HttpHeader(it.name, given(secrets.get(it.valueRef))) },
            insecureAcknowledged = config.insecureAcknowledged,
        )
    }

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

    /** Stores an [input] without problems. The workers have to know of it: [UploadWorkers.retryNow]. */
    public suspend fun save(input: EndpointInput) {
        val problems = input.problems()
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
}

private val urlRef = SecretRef("upload.custom.url")
private val credentialsRef = SecretRef("upload.custom.credentials")
private val addressForm = Regex("https?://[^/?#@\\s]+([/?#]\\S*)?", RegexOption.IGNORE_CASE)
private val headerName = Regex("[a-z0-9!#$%&'*+.^_`|~-]+")
private val printable = ' '..'~'

/** Set by the app, or part of the connection itself. */
private val reserved =
    setOf("host", "connection", "content-type", "content-length", "transfer-encoding", "user-agent", "accept")

private fun valueRef(header: String) = SecretRef("upload.custom.header.${header.lowercase()}")

private fun String.isAllowed(insecure: Boolean) = insecure || startsWith("https://", ignoreCase = true)

private fun Secret.toHeader(auth: EndpointAuth) =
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
