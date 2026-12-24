// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import kotlin.time.Duration.Companion.seconds

private val CONNECT_TIMEOUT = 10.seconds
private val REQUEST_TIMEOUT = 30.seconds

/** The HTTP client of this platform, without cookies and without a cache of its own. */
internal expect fun platformClient(configure: HttpClientConfig<*>.() -> Unit): HttpClient

/** No redirects: whoever sends a request decides where it may go. */
internal fun httpClient(): HttpClient =
    platformClient {
        followRedirects = false
        expectSuccess = false
        install(HttpTimeout) {
            connectTimeoutMillis = CONNECT_TIMEOUT.inWholeMilliseconds
            requestTimeoutMillis = REQUEST_TIMEOUT.inWholeMilliseconds
            // Without it the engine gives up earlier by itself: OkHttp after 10 s of silence
            socketTimeoutMillis = REQUEST_TIMEOUT.inWholeMilliseconds
        }
    }
