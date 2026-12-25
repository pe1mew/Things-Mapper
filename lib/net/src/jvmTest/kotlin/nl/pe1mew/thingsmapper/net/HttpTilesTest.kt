// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.TileAnswer
import nl.pe1mew.thingsmapper.core.TileValidators
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/** TC-MA-03, TC-N-06: against a server on this computer. */
class HttpTilesTest {
    private val requests = mutableListOf<Map<String, String>>()
    private var handle: (HttpExchange) -> Unit = { it.answer(200) }
    private val threads = Executors.newCachedThreadPool()
    private val server =
        HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply {
            executor = threads
            createContext("/") { exchange ->
                synchronized(requests) {
                    requests +=
                        exchange.requestHeaders.entries.associate { it.key.lowercase() to it.value.joinToString() }
                }
                exchange.use { handle(it) }
            }
            start()
        }
    private val base = "http://127.0.0.1:${server.address.port}"
    private val tiles = HttpTiles("ThingsMapper/test (+https://example.org)")

    @AfterTest
    fun stop() {
        server.stop(0)
        threads.shutdownNow()
    }

    private fun HttpExchange.answer(
        status: Int,
        body: ByteArray = byteArrayOf(),
        vararg headers: Pair<String, String>,
    ) {
        headers.forEach { (name, value) -> responseHeaders.add(name, value) }
        sendResponseHeaders(status, if (body.isEmpty()) -1 else body.size.toLong())
        if (body.isNotEmpty()) responseBody.write(body)
    }

    private fun get(
        path: String = "/1/0/0.png",
        validators: TileValidators = TileValidators(),
    ) = runBlocking { tiles.get(base + path, validators) }

    @Test
    fun aTileComesWithItsValidatorsAndItsTime() {
        handle = {
            it.answer(
                200,
                byteArrayOf(1, 2, 3),
                "ETag" to "\"a\"",
                "Last-Modified" to "x",
                "Cache-Control" to "public, max-age=3600",
                "Age" to "600",
            )
        }
        val tile = assertIs<TileAnswer.Tile>(get())
        assertContentEquals(byteArrayOf(1, 2, 3), tile.bytes)
        assertEquals(TileValidators("\"a\"", "x"), tile.validators)
        assertEquals(3000.seconds, tile.freshFor)
        assertEquals(true, tile.mayStore)
        val request = requests.single()
        assertEquals("ThingsMapper/test (+https://example.org)", request["user-agent"])
        assertNull(request["if-none-match"])
        assertNull(request["cache-control"], "the policy forbids to go around caches")
        assertNull(request["cookie"])
    }

    @Test
    fun aKnownTileIsAskedForOnlyWhenThereIsANewerOne() {
        handle = { it.answer(304, byteArrayOf(), "Cache-Control" to "max-age=60") }
        assertEquals(TileAnswer.NotModified(60.seconds), get(validators = TileValidators("\"a\"", "then")))
        assertEquals("\"a\"", requests.single()["if-none-match"])
        assertEquals("then", requests.single()["if-modified-since"])
    }

    @Test
    fun theTimeFollowsTheServer() {
        fun freshFor(vararg headers: Pair<String, String>): Duration? {
            handle = { it.answer(200, byteArrayOf(1), *headers) }
            return assertIs<TileAnswer.Tile>(get()).freshFor
        }
        assertNull(freshFor())
        assertEquals(Duration.ZERO, freshFor("Cache-Control" to "no-cache"))
        assertEquals(Duration.ZERO, freshFor("Cache-Control" to "max-age=5", "Age" to "9"))
        assertEquals(Duration.ZERO, freshFor("Expires" to "0"))
        // The server of the JDK sends the date of today by itself
        assertEquals(true, checkNotNull(freshFor("Expires" to "Fri, 31 Dec 2100 23:59:59 GMT")) > 1000.days)
        handle = { it.answer(200, byteArrayOf(1), "Cache-Control" to "no-store") }
        assertEquals(false, assertIs<TileAnswer.Tile>(get()).mayStore)
    }

    @Test
    fun aRefusalSaysWhenToComeBack() {
        handle = { it.answer(429, byteArrayOf(), "Retry-After" to "3600") }
        assertEquals(TileAnswer.Refused(429, 1.hours), get())
        handle = { it.answer(404) }
        assertEquals(TileAnswer.Refused(404), get())
    }

    @Test
    fun aRedirectIsFollowedOnlyOnTheSameHost() {
        handle = {
            if (it.requestURI.path ==
                "/new"
            ) {
                it.answer(200, byteArrayOf(7))
            } else {
                it.answer(302, byteArrayOf(), "Location" to "/new")
            }
        }
        assertContentEquals(byteArrayOf(7), assertIs<TileAnswer.Tile>(get()).bytes)
        requests.clear()
        handle = { it.answer(302, byteArrayOf(), "Location" to "http://localhost:${server.address.port}/new") }
        assertEquals(TileAnswer.Refused(302), get())
        assertEquals(1, requests.size)
        requests.clear()
        handle = { it.answer(302, byteArrayOf(), "Location" to "/round") }
        assertEquals(TileAnswer.Refused(302), get())
        assertEquals(4, requests.size)
    }

    @Test
    fun whatIsTooLargeOrDoesNotComeIsNoAnswer() {
        handle = { it.answer(200, ByteArray(1_000_001)) }
        assertIs<TileAnswer.NoAnswer>(get())
        server.stop(0)
        assertIs<TileAnswer.NoAnswer>(get())
    }

    /** The user can enter one (FDS-8.2). */
    @Test
    fun anAddressThatIsNoneIsNoAnswer() {
        for (address in listOf("https://a.example:99999/1", "https://[/1", "https://%zz/1", "nothing")) {
            assertIs<TileAnswer.NoAnswer>(runBlocking { tiles.get(address, TileValidators()) }, address)
        }
    }

    @Test
    fun atMostTwoAtATimeFromOneHost() {
        val now = AtomicInteger()
        val most = AtomicInteger()
        handle = {
            most.accumulateAndGet(now.incrementAndGet(), ::maxOf)
            Thread.sleep(20)
            now.decrementAndGet()
            it.answer(200, byteArrayOf(1))
        }
        runBlocking(Dispatchers.Default) { List(20) { async { tiles.get("$base/$it") } }.awaitAll() }
        assertEquals(20, requests.size)
        assertEquals(2, most.get())
    }
}
