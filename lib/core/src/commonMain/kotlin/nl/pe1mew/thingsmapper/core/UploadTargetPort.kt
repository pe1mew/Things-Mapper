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
    ) : HttpAnswer

    /** Timeout, or no connection. */
    public data class NoAnswer(
        val error: String,
    ) : HttpAnswer
}

/** Sends the POST requests of the uploads; follows no redirect (FDS-10.2). */
public interface HttpPort {
    public suspend fun send(request: HttpRequest): HttpAnswer
}

/** The settings of a target with their secrets, read when a request is built. */
public data class TargetConfig(
    val url: Secret,
    val headers: List<HttpHeader> = emptyList(),
)

/** One upload target module: a queue, a payload format and the networks it can carry (ADR-0014). */
public interface UploadTargetPort {
    public val target: TargetId
    public val format: PayloadFormat

    public fun accepts(type: NetworkServerType): Boolean

    public fun check(measurement: Measurement): CheckResult

    /** The [session] gives the installation id of the recording, and the app version (REQ-C-012). */
    public fun build(
        measurement: Measurement,
        session: Session,
        config: TargetConfig,
    ): HttpRequest

    public fun classify(answer: HttpAnswer): UploadResult
}
