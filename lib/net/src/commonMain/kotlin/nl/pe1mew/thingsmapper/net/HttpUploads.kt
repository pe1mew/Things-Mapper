// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import io.ktor.client.HttpClient
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.request.preparePost
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.content.TextContent
import io.ktor.http.takeFrom
import io.ktor.utils.io.readBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.readString
import nl.pe1mew.thingsmapper.core.HttpAnswer
import nl.pe1mew.thingsmapper.core.HttpHeader
import nl.pe1mew.thingsmapper.core.HttpPort
import nl.pe1mew.thingsmapper.core.HttpRequest
import nl.pe1mew.thingsmapper.core.Secret

/** More than any upload service says; a web page may be longer, and is no answer anyway. */
private const val MOST_CHARACTERS = 64_000L
private const val MILLIS = 1000L

/** Sends uploads over HTTP (TDS-6.2), with a [userAgent] that names the application. */
public class HttpUploads internal constructor(
    private val userAgent: String,
    private val open: () -> HttpClient,
) : HttpPort {
    public constructor(userAgent: String) : this(userAgent, ::httpClient)

    private val lock = Mutex()
    private var client: HttpClient? = null

    /** With the client go its connections; the next request makes a new one. */
    override suspend fun release() {
        lock.withLock {
            client?.close()
            client = null
        }
    }

    override suspend fun send(request: HttpRequest): HttpAnswer =
        answer { post(lock.withLock { client ?: open().also { client = it } }, request) }

    override suspend fun get(
        url: Secret,
        headers: List<HttpHeader>,
    ): HttpAnswer = answer { open().use { client -> get(client, url, headers) } }

    @Suppress("TooGenericExceptionCaught") // Each engine has exceptions of its own for a connection that fails
    private suspend fun answer(request: suspend () -> HttpAnswer): HttpAnswer =
        try {
            request()
        } catch (e: CancellationException) {
            // The engine may cancel a request by itself; that is no reason to stop whoever asked
            currentCoroutineContext().ensureActive()
            HttpAnswer.NoAnswer(e.kind())
        } catch (e: Exception) {
            HttpAnswer.NoAnswer(e.kind())
        }

    private suspend fun post(
        client: HttpClient,
        request: HttpRequest,
    ): HttpAnswer =
        client
            .preparePost(request.url.reveal()) {
                header(HttpHeaders.UserAgent, userAgent)
                request.headers.forEach { header(it.name, it.value.reveal()) }
                setBody(TextContent(request.body, ContentType.parse(request.contentType)))
            }.execute { it.toAnswer(Url(request.url.reveal())) }

    private suspend fun get(
        client: HttpClient,
        url: Secret,
        headers: List<HttpHeader>,
    ): HttpAnswer =
        client
            .prepareGet(url.reveal()) {
                header(HttpHeaders.UserAgent, userAgent)
                headers.forEach { header(it.name, it.value.reveal()) }
            }.execute { it.toAnswer(Url(url.reveal())) }

    private suspend fun HttpResponse.toAnswer(url: Url): HttpAnswer =
        HttpAnswer.Response(
            status = status.value,
            contentType = headers[HttpHeaders.ContentType],
            body = bodyAsChannel().readBuffer(MOST_CHARACTERS).readString(),
            retryAfterSeconds = headers.retryAfter(),
            redirectTo = headers[HttpHeaders.Location]?.let { runCatching { url.origin(it) }.getOrNull() },
        )
}

/** Never the message of an exception: it may hold the whole address, and with it a token (FDS-10.4). */
private fun Exception.kind(): String =
    when (this) {
        is HttpRequestTimeoutException, is ConnectTimeoutException, is SocketTimeoutException -> "Timeout"
        else -> this::class.simpleName ?: "No connection"
    }

/** Seconds, or a date by the clock of the server. */
private fun Headers.retryAfter(): Long? {
    val text = get(HttpHeaders.RetryAfter)?.trim()
    val now = date(HttpHeaders.Date)
    return text?.toLongOrNull()
        ?: date(HttpHeaders.RetryAfter)?.let { until -> now?.let { (until.timestamp - it.timestamp) / MILLIS } }
}

private fun Url.origin(location: String): String =
    URLBuilder(this).takeFrom(location).build().let { "${it.protocol.name}://${it.host}" }
