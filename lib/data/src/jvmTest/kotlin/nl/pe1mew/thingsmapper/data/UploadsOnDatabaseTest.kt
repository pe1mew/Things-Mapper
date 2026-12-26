// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import nl.pe1mew.thingsmapper.core.Binding
import nl.pe1mew.thingsmapper.core.BindingId
import nl.pe1mew.thingsmapper.core.CurrentPosition
import nl.pe1mew.thingsmapper.core.CustomEndpoint
import nl.pe1mew.thingsmapper.core.Diagnostics
import nl.pe1mew.thingsmapper.core.EndpointAuth
import nl.pe1mew.thingsmapper.core.EndpointInput
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.HttpHeader
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionSettings
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SessionController
import nl.pe1mew.thingsmapper.core.SessionRecovery
import nl.pe1mew.thingsmapper.core.SessionServices
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.SessionStores
import nl.pe1mew.thingsmapper.core.StoredUplink
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadRules
import nl.pe1mew.thingsmapper.core.UploadServices
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.core.UploadWorkers
import nl.pe1mew.thingsmapper.format.ingress.v4.IngressTarget
import nl.pe1mew.thingsmapper.format.tts.TtsV3Adapter
import nl.pe1mew.thingsmapper.net.HttpUploads
import nl.pe1mew.thingsmapper.testing.Fixtures
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import nl.pe1mew.thingsmapper.testing.MemorySettings
import nl.pe1mew.thingsmapper.testing.ScriptedConnectivity
import nl.pe1mew.thingsmapper.testing.ScriptedLink
import nl.pe1mew.thingsmapper.testing.ScriptedPositionSource
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.examplePosition
import nl.pe1mew.thingsmapper.testing.exampleSession
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

private const val TOPIC = "v3/coverage-test@ttn/devices/mapper-1/up"

/** One request as a [StubIngress] got it. */
private class Received(
    val headers: Map<String, String>,
    val body: JsonObject,
) {
    val counter: Int = text("counter").toInt()

    fun text(name: String): String = (body.getValue(name) as JsonPrimitive).content
}

/** An upload service on this computer. */
private class StubIngress {
    private val threads = Executors.newCachedThreadPool()
    private var server: HttpServer? = null
    val port: Int = java.net.ServerSocket(0).use { it.localPort }
    val requests: MutableList<Received> = Collections.synchronizedList(mutableListOf())
    val underWay = AtomicInteger()
    val mostAtOnce = AtomicInteger()

    /** Runs before the answer to a request. */
    @Volatile
    var before: (Received) -> Unit = {}

    /** A connection of another test that runs beside this one may have the port for a moment. */
    private fun create(): HttpServer {
        val address = InetSocketAddress(InetAddress.getLoopbackAddress(), port)
        return generateSequence { runCatching { HttpServer.create(address, 0) } }
            .onEachIndexed { attempt, result -> if (result.isFailure && attempt < 50) Thread.sleep(100) }
            .take(51)
            .first { it.isSuccess }
            .getOrThrow()
    }

    fun open() {
        server =
            create().apply {
                executor = threads
                createContext("/") { exchange ->
                    exchange.use {
                        val body = it.requestBody.readBytes().decodeToString()
                        val headers =
                            it.requestHeaders.entries.associate { (k, v) ->
                                k.lowercase() to v.joinToString()
                            }
                        val received = Received(headers, Json.parseToJsonElement(body) as JsonObject)
                        requests += received
                        mostAtOnce.accumulateAndGet(underWay.incrementAndGet(), ::maxOf)
                        before(received)
                        underWay.decrementAndGet()
                        val answer =
                            """{"success":true,"message":"New packet accepted into queue"}"""
                                .encodeToByteArray()
                        it.sendResponseHeaders(200, answer.size.toLong())
                        it.responseBody.write(answer)
                    }
                }
                start()
            }
    }

    fun close() {
        server?.stop(0)
        threads.shutdownNow()
    }
}

/** The uploads as an app has them, with its database and real connections, in real time. */
class UploadsOnDatabaseTest {
    private val folder: Path = Files.createTempDirectory("things-mapper")
    private val ingress = StubIngress()
    private val own = StubIngress()
    private val settings = MemorySettings()
    private val secrets = MemorySecrets()
    private val session = exampleSession(startedAt = SystemClock.now())
    private val profile =
        Profile(ProfileId("profile-1"), "TTN", NetworkServerType.TTS_V3, "host", 8883, deviceIds = listOf("mapper-1"))

    @AfterTest
    fun clean() {
        ingress.close()
        own.close()
        folder.toFile().deleteRecursively()
    }

    private inner class App(
        val database: LocalDatabase,
        val scope: CoroutineScope,
    ) {
        val stores = database.run { SessionStores(sessions, measurements, fixes, outbox, profiles) }
        val diagnostics = Diagnostics(database.events, SystemClock)
        val endpoint = CustomEndpoint(settings, secrets)
        val rules =
            UploadRules(
                listOf(
                    IngressTarget.ttnMapper("NS_TTS_V3://", "http://127.0.0.1:${ingress.port}/android/v4/"),
                    IngressTarget.custom(),
                ),
                settings,
                database.profiles,
                endpoint,
            )
        val http = HttpUploads("ThingsMapper/0.1.0 (test)")
        val workers =
            UploadWorkers(
                UploadServices(stores, database.targets, http, ScriptedConnectivity(), diagnostics, SystemClock),
                rules,
                scope,
            )

        suspend fun count(
            target: TargetId,
            state: OutboxState,
        ): Int =
            database.sessions
                .summary(session.id)
                .first()
                ?.uploads
                ?.get(target)
                ?.get(state)
                ?.toInt() ?: 0

        /** As the pipeline stores them. */
        suspend fun store(number: Int) {
            val good = examplePosition().copy(accuracyM = 4.0, satellites = 9, hdop = 0.9)
            repeat(number) {
                val measurement =
                    exampleMeasurement("m-%03d".format(it), seconds = it, position = good)
                        .copy(fCnt = it.toLong(), experiment = null, receivedAt = SystemClock.now())
                stores.measurements.storeUplink(
                    StoredUplink(measurement, emptyList(), rules.itemsFor(measurement, session)),
                )
                workers.wake()
            }
        }

        suspend fun await(condition: suspend () -> Boolean) =
            withTimeout(20.seconds) { while (!condition()) delay(5.milliseconds) }
    }

    /** One run of the app, from its start to its end without a word. */
    private suspend fun onApp(test: suspend App.() -> Unit) {
        val database = openDatabase(folder.resolve("test.db"), SystemClock)
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val app = App(database, scope)
        database.run { SessionRecovery(sessions, measurements, fixes, outbox, app.rules) }.run(app.rules.targets)
        app.workers.start()
        app.test()
        scope.coroutineContext.job.cancelAndJoin()
        app.http.release()
        database.close()
    }

    private suspend fun App.prepare() {
        database.profiles.save(profile)
        settings.set(UploadSettings.consent, true)
        settings.set(UploadSettings.customEnabled, true)
        val headers = listOf(HttpHeader("X-Experiment", Secret("{experiment}")))
        val url = Secret("http://127.0.0.1:${own.port}/hook/t0ken")
        endpoint.save(EndpointInput(url, EndpointAuth.BEARER, Secret("b34rer"), headers, insecureAcknowledged = true))
    }

    /** TC-UP-04 and TC-UP-08: ttnmapper.org is down, the own server is not; the app ends and starts again. */
    @Test
    fun nothingIsLostWhileAServerIsDown() =
        runBlocking(Dispatchers.Default) {
            own.open()
            onApp {
                prepare()
                database.sessions.start(session)
                store(100)
                await { count(TargetId.CUSTOM, OutboxState.DONE) == 100 && workers.isHeld() }
                assertEquals(0, count(TargetId.TTNMAPPER, OutboxState.DONE))
                assertEquals(0, count(TargetId.TTNMAPPER, OutboxState.EXPIRED))
            }
            ingress.open()
            onApp { await { count(TargetId.TTNMAPPER, OutboxState.DONE) == 100 } }
            assertEquals((0..<100).toList(), ingress.requests.map { it.counter }.sorted())
            assertEquals(setOf(session.installationId.value), ingress.requests.map { it.text("userid") }.toSet())
            assertEquals(setOf("thingsmapper/0.1.0 (test)"), ingress.requests.map { it.agent() }.toSet())
            assertTrue(ingress.requests.none { "authorization" in it.headers || "x-experiment" in it.headers })
            assertEquals(100, own.requests.size)
            assertEquals(setOf("Bearer b34rer"), own.requests.map { it.headers["authorization"] }.toSet())
            assertEquals(setOf("it's \"quoted\"; %C3%BC"), own.requests.map { it.headers["x-experiment"] }.toSet())
        }

    private fun UploadWorkers.isHeld() =
        status
            .getValue(TargetId.TTNMAPPER)
            .value.state.silentInARow >= 3

    private fun Received.agent() = headers.getValue("user-agent").lowercase()

    /** TC-UP-07. */
    @Test
    fun atMostTwoRequestsAtOnce() =
        runBlocking(Dispatchers.Default) {
            ingress.before = { Thread.sleep(50) }
            ingress.open()
            own.open()
            onApp {
                prepare()
                database.sessions.start(session)
                store(50)
                await { count(TargetId.TTNMAPPER, OutboxState.DONE) == 50 }
            }
            assertEquals(2, ingress.mostAtOnce.get())
            assertEquals(50, ingress.requests.size)
        }

    /** TC-SE-11: *Stop* while one request is answered late and another one never. */
    @Test
    fun aStopIsAStop() =
        runBlocking(Dispatchers.Default) {
            val never = CountDownLatch(1)
            ingress.before = { if (it.counter == 0) Thread.sleep(3000) else never.await() }
            ingress.open()
            onApp {
                prepare()
                settings.set(UploadSettings.customEnabled, false)
                val link = ScriptedLink()
                val source = ScriptedPositionSource()
                val position = CurrentPosition(listOf(source), SystemClock, scope) { PositionSettings() }
                val services = SessionServices(stores, position, workers, diagnostics, SystemClock)
                val controller = SessionController(services, scope)
                val config = LinkConfig("host", 8883, tls = true, topics = TtsV3Adapter.topics(profile))
                val binding = Binding(BindingId("b"), profile, link, config, Secret(""), TtsV3Adapter, rules)
                assertTrue(controller.start(session, listOf(binding)))
                await { controller.state.value is SessionState.Running && source.fixes.subscriptionCount.value > 0 }
                val moving =
                    listOf(
                        0,
                        1,
                    ).map { Fix(SystemClock.now(), 52.0 + it, 5.0, PositionLabel.GPS, accuracyM = 4.0) }
                source.fixes.tryEmit(moving.first())
                // Else the first uplinks may have no position, and so no upload
                await { position.state.value is PositionState.Current }
                repeat(22) { link.deliver(uplink(it)) }
                await { ingress.requests.size == 2 }
                source.fixes.tryEmit(moving.last().copy(time = SystemClock.now()))
                link.deliver(uplink(22))
                val took = measureTime { controller.stop() }
                assertTrue(took < 12.seconds, "$took")
                assertEquals(1, count(TargetId.TTNMAPPER, OutboxState.DONE))
                assertEquals(22, count(TargetId.TTNMAPPER, OutboxState.DISCARDED))
                delay(1.seconds)
                assertEquals(2, ingress.requests.size)
            }
            never.countDown()
        }

    /** The message of the fixture, received now. */
    private fun uplink(fCnt: Int): RawMessage {
        val now = SystemClock.now()
        val text = Instant.ofEpochSecond(0, now.value).toString()
        val json =
            Fixtures.tts
                .getValue("lora-sf8")
                .replace("\"f_cnt\": 42", "\"f_cnt\": $fCnt")
                .replace(Regex("\"received_at\": \"[^\"]*\""), "\"received_at\": \"$text\"")
        return RawMessage(TOPIC, json.encodeToByteArray(), now)
    }
}
