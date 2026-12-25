// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** A header of an upload request; its value may be a token. */
public data class HttpHeader(
    val name: String,
    val value: Secret,
)

public data class HttpRequest(
    /** Some services put a token in the path. */
    val url: Secret,
    val headers: List<HttpHeader>,
    val contentType: String,
    val body: String,
)

public sealed interface HttpAnswer {
    public data class Response(
        val status: Int,
        val contentType: String?,
        val body: String,
        val retryAfterSeconds: Long? = null,
        /** Where a redirect points to: scheme and host only, the rest may hold a token. */
        val redirectTo: String? = null,
    ) : HttpAnswer

    /** Timeout, or no connection; [error] never holds the address, which may be a secret. */
    public data class NoAnswer(
        val error: String,
    ) : HttpAnswer
}

/** Sends the POST requests of the uploads, and asks; follows no redirect (FDS-10.2). Throws nothing. */
public interface HttpPort {
    public suspend fun send(request: HttpRequest): HttpAnswer

    /** One GET request, over a connection of its own that is closed after it. */
    public suspend fun get(
        url: Secret,
        headers: List<HttpHeader>,
    ): HttpAnswer

    /** Nothing is to be sent for now: closes the connections that are kept for a next request. */
    public suspend fun release()
}

/** Where the requests of a target go, with the secrets; read when a request is built. */
public data class TargetConfig(
    val url: Secret,
    val headers: List<HttpHeader> = emptyList(),
)

/** One upload target module: a queue, a payload format and the networks it can carry (ADR-0014). */
public interface UploadTargetPort {
    public val target: TargetId
    public val format: PayloadFormat

    /** What the network ids start with that this target can carry; null when it carries every measurement. */
    public val networks: String?

    /** The address of a service that is always the same; null when the user gives it. */
    public val address: String?

    /** The upload check (FDS-10.5): the same verdict for every target. */
    public fun check(measurement: Measurement): CheckResult

    /** The [session] gives the installation id of the recording, and the app version (REQ-C-012). */
    public fun build(
        measurement: Measurement,
        session: Session,
        config: TargetConfig,
    ): HttpRequest

    public fun classify(answer: HttpAnswer): UploadResult
}

public fun UploadTargetPort.accepts(measurement: Measurement): Boolean =
    networks?.let { measurement.networkId?.startsWith(it) == true } ?: true

/** A module that brings measurements to one target, in one format (ADR-0014). */
public interface UploadTargetModule : InterfaceModule {
    override val kind: InterfaceKind get() = InterfaceKind.UPLOAD_TARGET

    public val port: UploadTargetPort
}
