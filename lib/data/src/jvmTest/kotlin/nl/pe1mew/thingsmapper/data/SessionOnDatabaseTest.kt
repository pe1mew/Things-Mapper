// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import nl.pe1mew.thingsmapper.core.Binding
import nl.pe1mew.thingsmapper.core.BindingId
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.CurrentPosition
import nl.pe1mew.thingsmapper.core.Diagnostics
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.OutboxPlan
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.ParseError
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionMethod
import nl.pe1mew.thingsmapper.core.PositionSettings
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SessionController
import nl.pe1mew.thingsmapper.core.SessionEnd
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SessionRecovery
import nl.pe1mew.thingsmapper.core.SessionServices
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.SessionStores
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadControl
import nl.pe1mew.thingsmapper.format.tts.TtsV3Adapter
import nl.pe1mew.thingsmapper.testing.Fixtures
import nl.pe1mew.thingsmapper.testing.ScriptedLink
import nl.pe1mew.thingsmapper.testing.ScriptedPositionSource
import nl.pe1mew.thingsmapper.testing.exampleItem
import nl.pe1mew.thingsmapper.testing.exampleSession
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

private const val TOPIC = "v3/coverage-test@ttn/devices/mapper-1/up"

internal object SystemClock : Clock {
    override fun now() = Instant.now().run { EpochNanos(epochSecond * 1_000_000_000 + nano) }

    override fun monotonicNanos(): Long = System.nanoTime()
}

private object NoUploads : UploadControl {
    override fun sessionStarted() = Unit

    override fun wake() = Unit

    override suspend fun <T> pause(
        limit: Duration,
        block: suspend () -> T,
    ): T = block()
}

/** A whole session on the real database, with messages as the network sends them, in real time. */
class SessionOnDatabaseTest {
    private val folder: Path = Files.createTempDirectory("things-mapper")
    private val file = folder.resolve("test.db")
    private val session = exampleSession(startedAt = SystemClock.now())
    private val link = ScriptedLink()
    private val source = ScriptedPositionSource()
    private val plan = OutboxPlan { measurement, _ -> listOf(exampleItem(measurement.id.value)) }
    private val message = Fixtures.tts.getValue("lora-sf8")

    @AfterTest
    fun clean() {
        folder.toFile().deleteRecursively()
    }

    private class App(
        val controller: SessionController,
        val diagnostics: Diagnostics,
        val database: LocalDatabase,
        val scope: CoroutineScope,
    )

    private fun onSession(test: suspend App.() -> Unit) =
        runBlocking(Dispatchers.Default) {
            val database = openDatabase(file, SystemClock)
            val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
            val diagnostics = Diagnostics(database.events, SystemClock)
            val position = CurrentPosition(listOf(source), SystemClock, scope) { PositionSettings() }
            val stores = database.run { SessionStores(sessions, measurements, fixes, outbox, profiles) }
            val services = SessionServices(stores, position, NoUploads, diagnostics, SystemClock)
            val app = App(SessionController(services, scope), diagnostics, database, scope)
            val profile =
                Profile(ProfileId("p"), "TTN", NetworkServerType.TTS_V3, "host", 8883, deviceIds = listOf("mapper-1"))
            database.profiles.save(profile)
            val config = LinkConfig("host", 8883, tls = true, topics = TtsV3Adapter.topics(profile))
            val binding = Binding(BindingId("b"), profile, link, config, Secret(""), TtsV3Adapter, plan)
            assertTrue(app.controller.start(session, listOf(binding)))
            app.await { controller.state.value is SessionState.Running && source.fixes.subscriptionCount.value > 0 }
            app.test()
            scope.coroutineContext.job.cancelAndJoin()
            database.close()
        }

    private suspend fun App.await(condition: suspend App.() -> Boolean) =
        withTimeout(20.seconds) { while (!condition()) delay(5.milliseconds) }

    private suspend fun LocalDatabase.stored(): List<Measurement> = measurements.measurements(session.id).toList()

    /** The message of the fixture, received now. */
    private fun uplink(fCnt: Int): RawMessage {
        val now = SystemClock.now()
        val text = Instant.ofEpochSecond(0, now.value).toString()
        val json =
            message
                .replace("\"f_cnt\": 42", "\"f_cnt\": $fCnt")
                .replace(Regex("\"received_at\": \"[^\"]*\""), "\"received_at\": \"$text\"")
        return RawMessage(TOPIC, json.encodeToByteArray(), now)
    }

    private fun fix(lat: Double) = Fix(SystemClock.now(), lat, 5.0, PositionLabel.GPS, accuracyM = 4.0)

    /** TC-IN-06: malformed, empty, too large, from another topic, binary; and then an uplink. */
    @Test
    fun malformedMessagesAreCountedAndTheSessionGoesOn() =
        onSession {
            val bad =
                listOf(
                    TOPIC to "{\"password\": \"hidden\", \"end_device_ids\"".encodeToByteArray(),
                    TOPIC to ByteArray(0),
                    TOPIC to message.replace("AQ==", "A".repeat(100_000)).encodeToByteArray(),
                    "another/topic" to "{}".encodeToByteArray(),
                    TOPIC to byteArrayOf(0x0a, 0x12, 0x7f, -1, -2, 0),
                )
            bad.forEach { (topic, payload) -> link.deliver(RawMessage(topic, payload, SystemClock.now())) }
            // The event is stored after the message is counted
            await {
                database.events
                    .events()
                    .first()
                    .count { it.kind.name == "PARSE_ERROR" } == 5
            }
            assertEquals(5, diagnostics.counters.value.parseErrors)
            val reasons = listOf(ParseError.NOT_JSON, ParseError.NOT_JSON, ParseError.TOO_LARGE)
            assertEquals(
                reasons,
                diagnostics.samples.value
                    .map { it.reason }
                    .take(3),
            )
            assertTrue(diagnostics.samples.value.none { "hidden" in it.text || it.text.length > 4096 })
            link.deliver(uplink(1))
            await { database.stored().size == 1 }
            assertIs<SessionState.Running>(controller.state.value)
            controller.stop()
        }

    /** TC-IN-15 and TC-P-05; `-Pload=10x60` is what the test plan asks for, every build does it faster. */
    @Test
    fun aBurstIsStoredInOrder() =
        onSession {
            val rate = Integer.getInteger("load.rate", 100)
            val total = rate * Integer.getInteger("load.seconds", 6)
            val moving =
                scope.launch {
                    var step = 0
                    while (true) {
                        source.fixes.tryEmit(fix(52.0 + step++ / 1000.0))
                        delay(1.seconds)
                    }
                }
            val started = SystemClock.monotonicNanos()
            repeat(total) { i ->
                link.deliver(uplink(i))
                delay(1.seconds * (i + 1) / rate - (SystemClock.monotonicNanos() - started).nanoseconds)
            }
            await { diagnostics.counters.value.queueDepth == 0 }
            moving.cancelAndJoin()
            controller.stop()
            val counted = diagnostics.counters.value
            val stored = database.stored()
            println("PIPELINE $total uplinks: deepest queue ${counted.deepestQueue}, delay ${counted.delays}")
            assertEquals(total.toLong() to 0L, counted.run { messages to dropped })
            assertEquals((0L..<total).toList(), stored.map { it.fCnt })
            assertTrue(counted.deepestQueue < 100, "${counted.deepestQueue}")
            assertTrue(stored.all { it.position?.method in setOf(PositionMethod.INTERPOLATED, PositionMethod.NEAREST) })
            val summary = checkNotNull(database.sessions.summary(session.id).first())
            assertEquals(mapOf(OutboxState.DISCARDED to total.toLong()), summary.uploads[TargetId.CUSTOM])
            val gateways = database.measurements.gateways()
            assertEquals(listOf(total.toLong()), gateways.map { it.receptions })
        }

    /** TC-PO-14: the app ends without a stop, with a provisional point. */
    @Test
    fun theNextStartSettlesOnTheStoredTrack() {
        onSession {
            source.fixes.tryEmit(fix(52.0))
            await { database.fixes.between(session.id, session.startedAt, SystemClock.now()).isNotEmpty() }
            link.deliver(uplink(1))
            await { database.stored().isNotEmpty() }
            assertEquals(1, database.measurements.provisional(session.id).size)
        }
        runBlocking(Dispatchers.Default) {
            val database = openDatabase(file, SystemClock)
            val recovery =
                database
                    .run { SessionRecovery(sessions, measurements, fixes, outbox, plan) }
                    .run(TargetId.entries.toSet())
            assertEquals(listOf(SessionId("session-1") to 1L), recovery.sessions.map { it.session to it.waiting })
            val settled = database.stored().single()
            assertEquals(PositionMethod.NEAREST, settled.position?.method)
            val row =
                database.sessions
                    .sessions()
                    .first()
                    .single()
            assertEquals(SessionEnd.INTERRUPTED, row.endedBy)
            assertNotEquals(null, row.endedAt)
            database.close()
        }
    }
}
