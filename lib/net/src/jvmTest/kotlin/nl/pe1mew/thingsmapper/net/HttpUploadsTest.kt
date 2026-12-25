// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import nl.pe1mew.thingsmapper.core.HttpAnswer
import nl.pe1mew.thingsmapper.core.HttpHeader
import nl.pe1mew.thingsmapper.core.HttpRequest
import nl.pe1mew.thingsmapper.core.Secret
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections
import kotlin.concurrent.thread
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue

/** TC-UP-06, TC-UP-20, TC-N-07: against a server on this computer that keeps the bytes as they came. */
class HttpUploadsTest {
    private val server = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
    private val sockets = Collections.synchronizedList(mutableListOf<Socket>())
    private val requests = Collections.synchronizedList(mutableListOf<String>())

    /** The whole answer; null: none, the connection stays open. */
    @Volatile
    private var answer: String? = ok("""{"success":true}""")
    private val uploads = HttpUploads("ThingsMapper/0.1.0 (test)")

    init {
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                sockets += socket
                thread(isDaemon = true) {
                    try {
                        serve(socket)
                    } catch (_: IOException) {
                        socket.close()
                    }
                }
            }
        }
    }

    private fun serve(socket: Socket) {
        val input = socket.getInputStream().buffered()
        while (true) {
            val head = input.head().ifEmpty { break }
            val length =
                Regex("(?i)content-length: (\\d+)")
                    .find(head)
                    ?.groupValues
                    ?.get(1)
                    ?.toInt() ?: 0
            requests += head + input.readNBytes(length).decodeToString()
            answer?.let {
                socket.getOutputStream().write(it.encodeToByteArray())
                socket.getOutputStream().flush()
            }
        }
        socket.close()
    }

    private fun InputStream.head(): String {
        val text = StringBuilder()
        while (!text.endsWith("\r\n\r\n")) {
            val next = read()
            if (next < 0) return ""
            text.append(next.toChar())
        }
        return text.toString()
    }

    private fun ok(
        body: String,
        status: String = "200 OK",
        vararg headers: String,
    ) = (listOf("HTTP/1.1 $status", "Content-Length: ${body.encodeToByteArray().size}") + headers)
        .joinToString("\r\n", postfix = "\r\n\r\n") + body

    private fun send(
        path: String = "/up",
        port: Int = server.localPort,
        vararg headers: Pair<String, String>,
    ) = runBlocking { uploads.send(request(path, port, *headers)) }

    private fun request(
        path: String = "/up",
        port: Int = server.localPort,
        vararg headers: Pair<String, String>,
    ) = HttpRequest(
        Secret("http://127.0.0.1:$port$path"),
        headers.map { HttpHeader(it.first, Secret(it.second)) },
        "application/json",
        """{"a":"é"}""",
    )

    @AfterTest
    fun stop() {
        server.close()
        sockets.toList().forEach { it.close() }
    }

    /** TC-SE-11: after *Stop* no connection stays open; the next request makes a new one. */
    @Test
    fun releaseClosesTheConnection() {
        send()
        assertFalse(sockets.single().isClosed)
        runBlocking {
            uploads.release()
            withTimeout(5.seconds) { while (!sockets.single().isClosed) delay(10.milliseconds) }
        }
        assertIs<HttpAnswer.Response>(send())
        assertEquals(2, sockets.size)
    }

    /** FDS-1.2: the question about a key goes where it is sent and leaves nothing open. */
    @Test
    fun asksOnceAndClosesTheConnection() {
        fun ask() =
            runBlocking {
                val url = Secret("http://127.0.0.1:${server.localPort}/api?x=1")
                uploads.get(url, listOf(HttpHeader("Authorization", Secret("Bearer t"))))
            }
        assertEquals(HttpAnswer.Response(200, null, """{"success":true}"""), ask())
        val lines = requests.single().trim().lines()
        assertEquals("GET /api?x=1 HTTP/1.1", lines.first().trim())
        val headers = lines.map { it.trim().lowercase() }
        for (header in listOf("authorization: bearer t", "user-agent: thingsmapper/0.1.0 (test)")) {
            assertTrue(header in headers, header)
        }
        runBlocking { withTimeout(5.seconds) { while (!sockets.single().isClosed) delay(10.milliseconds) } }

        answer = ok("", "302 Found", "Location: http://127.0.0.1:${server.localPort}/other")
        assertEquals(302, assertIs<HttpAnswer.Response>(ask()).status)
        assertEquals(2, requests.size)
        server.close()
        assertIs<HttpAnswer.NoAnswer>(ask())
    }

    @Test
    fun sendsWhatItIsTold() {
        val answer =
            send(
                "/hook/a%2Fb+c;d?x=1%20&y=%C3%A9",
                headers =
                    arrayOf(
                        "X-Key" to "k 1",
                        "Authorization" to "Bearer t",
                    ),
            )
        assertEquals(HttpAnswer.Response(200, null, """{"success":true}"""), answer)
        val lines = requests.single().split("\r\n")
        assertEquals("POST /hook/a%2Fb+c;d?x=1%20&y=%C3%A9 HTTP/1.1", lines.first())
        val headers = lines.drop(1).map { it.lowercase() }
        listOf(
            "content-type: application/json",
            "content-length: 10",
            "x-key: k 1",
            "authorization: bearer t",
            "user-agent: thingsmapper/0.1.0 (test)",
        ).forEach { assertEquals(1, headers.count { line -> line == it }, "$it in $headers") }
        assertEquals(1, headers.count { it.startsWith("user-agent") })
        assertFalse(headers.any { it.startsWith("cookie") })
        assertTrue(requests.single().endsWith("""{"a":"é"}"""))
    }

    @Test
    fun givesTheAnswerAsItCame() {
        val body = """{"success":false,"message":"accuracy too low"}"""
        answer = ok(body, "200 OK", "Content-Type: application/json; charset=utf-8")
        assertEquals(HttpAnswer.Response(200, "application/json; charset=utf-8", body), send())
        answer = ok("", "429 Too Many Requests", "Retry-After: 120")
        assertEquals(120, assertIs<HttpAnswer.Response>(send()).retryAfterSeconds)
        val at = "Date: Wed, 21 Oct 2015 07:28:00 GMT"
        answer = ok("", "503 Service Unavailable", at, "Retry-After: Wed, 21 Oct 2015 07:30:00 GMT")
        assertEquals(120, assertIs<HttpAnswer.Response>(send()).retryAfterSeconds)
        answer = ok("", "503 Service Unavailable", "Retry-After: soon")
        assertEquals(null, assertIs<HttpAnswer.Response>(send()).retryAfterSeconds)
    }

    /** TC-UP-20: the place that a redirect names gets nothing, and only its host is told. */
    @Test
    fun followsNoRedirect() {
        val places =
            listOf(
                "https://login.example.test/t0ken?x" to "https://login.example.test",
                "/other" to "http://127.0.0.1",
            )
        places.forEach { (location, origin) ->
            listOf(301, 302, 307, 308).forEach { status ->
                answer = ok("", "$status Moved", "Location: $location")
                val answer = assertIs<HttpAnswer.Response>(send())
                assertEquals(status to origin, answer.status to answer.redirectTo)
            }
        }
        assertEquals(List(8) { "/up" }, requests.map { it.split(' ')[1] })
    }

    /** A page of any length does not fill the memory. */
    @Test
    fun readsNoMoreThanItNeeds() {
        answer = ok("x".repeat(3_000_000), "200 OK", "Content-Type: text/html")
        assertEquals(64_000, assertIs<HttpAnswer.Response>(send()).body.length)
        answer = ok("fine")
        assertEquals("fine", assertIs<HttpAnswer.Response>(send()).body)
    }

    /** FDS-10.4: the address may hold a token, so no error names it. */
    @Test
    fun anErrorDoesNotNameTheAddress() {
        val closed = ServerSocket(0).use { it.localPort }
        val refused = assertIs<HttpAnswer.NoAnswer>(send("/t0ken", closed))
        assertEquals("ConnectException", refused.error)
        val unknown = HttpRequest(Secret("https://t0ken.invalid/t0ken"), emptyList(), "application/json", "{}")
        val nowhere = assertIs<HttpAnswer.NoAnswer>(runBlocking { uploads.send(unknown) })
        assertFalse("t0ken" in nowhere.error, nowhere.error)
        val odd =
            assertIs<HttpAnswer.NoAnswer>(runBlocking { uploads.send(unknown.copy(url = Secret("t0ken://a:b:c"))) })
        assertFalse("t0ken" in odd.error, odd.error)
    }

    /** TC-N-07. */
    @Test
    fun givesUpAfterThirtySeconds() {
        answer = null
        val (result, time) = measureTimedValue { send("/t0ken") }
        assertEquals(HttpAnswer.NoAnswer("Timeout"), result)
        assertTrue(time in 29.seconds..33.seconds, "$time")
        // The next one is not hindered by it
        answer = ok("")
        assertIs<HttpAnswer.Response>(send())
    }

    /** TC-SE-11: *Stop* breaks a request off, and then no connection is left. */
    @Test
    fun leavesNoConnectionBehind() =
        runBlocking {
            assertIs<HttpAnswer.Response>(uploads.send(request()))
            assertIs<HttpAnswer.Response>(uploads.send(request()))
            assertEquals(1, sockets.size, "one connection for both")
            answer = null
            val slow = launch(Dispatchers.Default) { uploads.send(request()) }
            withTimeout(5.seconds) { while (requests.size < 3) delay(10.milliseconds) }
            slow.cancelAndJoin()
            uploads.release()
            withTimeout(5.seconds) { while (sockets.any { !it.isClosed }) delay(10.milliseconds) }
            answer = ok("")
            assertIs<HttpAnswer.Response>(uploads.send(request()))
            assertEquals(2, sockets.size)
        }

    /** One that was asked for while the connections are closed simply opens a new one. */
    @Test
    fun aRequestAfterTheReleaseWorks() =
        runBlocking {
            repeat(20) {
                val answers = List(2) { async(Dispatchers.Default) { uploads.send(request()) } }
                answers.forEach { assertIs<HttpAnswer.Response>(it.await()) }
                uploads.release()
            }
        }
}
