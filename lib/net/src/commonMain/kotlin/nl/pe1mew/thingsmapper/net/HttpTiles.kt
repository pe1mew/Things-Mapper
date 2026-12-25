// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.fromHttpToGmtDate
import io.ktor.http.takeFrom
import io.ktor.util.date.GMTDate
import io.ktor.utils.io.readBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.io.readByteArray
import nl.pe1mew.thingsmapper.core.TileAnswer
import nl.pe1mew.thingsmapper.core.TilePort
import nl.pe1mew.thingsmapper.core.TileValidators
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val AT_ONCE_PER_HOST = 2
private const val MOST_REDIRECTS = 3
private const val MOST_BYTES = 1_000_000L

/**
 * Gets map tiles over HTTP (TDS-6.2), as the tile usage policy of OpenStreetMap asks: with a [userAgent] that names
 * the application, few at a time, and only what the server has newer than the tile at hand.
 */
public class HttpTiles internal constructor(
    private val userAgent: String,
    private val client: HttpClient,
) : TilePort {
    public constructor(userAgent: String) : this(userAgent, httpClient())

    private val lock = Mutex()
    private val hosts = mutableMapOf<String, Semaphore>()

    override suspend fun get(
        url: String,
        validators: TileValidators,
    ): TileAnswer {
        // The user can enter one of their own
        val address = runCatching { Url(url) }.getOrNull() ?: return TileAnswer.NoAnswer("no address")
        val permits = lock.withLock { hosts.getOrPut(address.host) { Semaphore(AT_ONCE_PER_HOST) } }
        return permits.withPermit { answer(address, validators) }
    }

    @Suppress("TooGenericExceptionCaught") // Each engine has exceptions of its own for a connection that fails
    private suspend fun answer(
        url: Url,
        validators: TileValidators,
    ): TileAnswer =
        try {
            follow(url, validators, MOST_REDIRECTS)
        } catch (e: TimeoutCancellationException) {
            TileAnswer.NoAnswer(e.toString())
        } catch (e: CancellationException) {
            // The engine may cancel a request by itself; that is no reason to stop whoever asked
            currentCoroutineContext().ensureActive()
            TileAnswer.NoAnswer(e.toString())
        } catch (e: Exception) {
            TileAnswer.NoAnswer(e.toString())
        }

    /** Follows a redirect only to the same host, and never from https to http. */
    private suspend fun follow(
        url: Url,
        validators: TileValidators,
        redirects: Int,
    ): TileAnswer {
        var next: Url? = null
        val answer =
            client
                .prepareGet(url) {
                    header(HttpHeaders.UserAgent, userAgent)
                    validators.etag?.let { header(HttpHeaders.IfNoneMatch, it) }
                    validators.lastModified?.let { header(HttpHeaders.IfModifiedSince, it) }
                }.execute { response ->
                    next =
                        response.headers[HttpHeaders.Location]?.takeIf { response.status.value in REDIRECTS }?.let(
                            url::to,
                        )
                    response.toAnswer()
                }
        val to = next?.takeIf { redirects > 0 && it.host == url.host && (it.protocol == url.protocol || it.isSecure()) }
        return if (to == null) answer else follow(to, validators, redirects - 1)
    }

    private suspend fun HttpResponse.toAnswer(): TileAnswer =
        when (status) {
            HttpStatusCode.OK -> tile()
            HttpStatusCode.NotModified -> TileAnswer.NotModified(headers.freshFor())
            else -> TileAnswer.Refused(status.value, headers[HttpHeaders.RetryAfter]?.trim()?.toLongOrNull()?.seconds)
        }

    private suspend fun HttpResponse.tile(): TileAnswer {
        val bytes = bodyAsChannel().readBuffer(MOST_BYTES + 1).readByteArray()
        if (bytes.size > MOST_BYTES) return TileAnswer.NoAnswer("a tile of more than $MOST_BYTES bytes")
        return TileAnswer.Tile(
            bytes = bytes,
            validators = TileValidators(headers[HttpHeaders.ETag], headers[HttpHeaders.LastModified]),
            freshFor = headers.freshFor(),
            mayStore = "no-store" !in headers.cacheControl(),
        )
    }

    private companion object {
        val REDIRECTS = setOf(301, 302, 303, 307, 308)
    }
}

private fun Url.to(location: String): Url = URLBuilder(this).takeFrom(location).build()

private fun Url.isSecure() = protocol.name == "https"

private fun Headers.cacheControl(): List<String> =
    getAll(HttpHeaders.CacheControl).orEmpty().flatMap { it.split(',') }.map { it.trim().lowercase() }

/** How long the answer may be used without asking again (RFC 9111); null when the server does not say. */
internal fun Headers.freshFor(): Duration? {
    val control = cacheControl()
    val maxAge =
        control
            .firstOrNull { it.startsWith("max-age=") }
            ?.substringAfter('=')
            ?.trim('"')
            ?.toLongOrNull()
    val age = get(HttpHeaders.Age)?.trim()?.toLongOrNull() ?: 0
    val fresh =
        when {
            "no-cache" in control || "no-store" in control -> Duration.ZERO
            maxAge != null -> (maxAge - age).seconds
            else -> expiresIn()
        }
    return fresh?.coerceAtLeast(Duration.ZERO)
}

/** By the clock of the server: that of a Raspberry Pi may be wrong. */
private fun Headers.expiresIn(): Duration? {
    val now = date(HttpHeaders.Date)
    if (now == null || HttpHeaders.Expires !in this) return null
    // A value that is no date means: not fresh any more
    val expires = date(HttpHeaders.Expires) ?: now
    return (expires.timestamp - now.timestamp).milliseconds
}

internal fun Headers.date(name: String): GMTDate? = runCatching { get(name)?.fromHttpToGmtDate() }.getOrNull()
