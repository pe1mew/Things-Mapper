// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.replay

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.parse
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.ReconnectingLink
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.net.MqttTransport
import nl.pe1mew.thingsmapper.testing.BrokerSettings
import nl.pe1mew.thingsmapper.testing.FakeBroker
import nl.pe1mew.thingsmapper.testing.Fixtures
import nl.pe1mew.thingsmapper.testing.RecordedMessage
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.rules.Timeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
import java.net.ServerSocket
import java.net.Socket
import java.util.Collections
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val HOST = "127.0.0.1"
private const val FILTER = "v3/+/devices/+/up"

/** With real connections, so in real time. */
class BrokerTest {
    private val folder = createTempDirectory("replay").toFile()

    /** A recording has no end of its own. */
    @get:Rule
    val timeout: Timeout = Timeout.seconds(60)

    @AfterTest
    fun clean() {
        folder.deleteRecursively()
    }

    private fun freePort() = ServerSocket(0).use { it.localPort }

    private fun config(port: Int) =
        LinkConfig(HOST, port, tls = false, topics = listOf(FILTER), insecureAcknowledged = true)

    /** Records while [action] runs. */
    private suspend fun recording(
        port: Int,
        action: suspend CoroutineScope.() -> Unit,
    ): List<RecordedMessage> =
        coroutineScope {
            val lines = Collections.synchronizedList(mutableListOf<String>())
            val isConnected = CompletableDeferred<Unit>()
            val link = ReconnectingLink(MqttTransport(SystemClock), SystemClock)
            val recorder =
                launch(Dispatchers.Default) {
                    record(link, config(port), Secret(""), lines::add) {
                        if (it == LinkState.Connected) isConnected.complete(Unit)
                    }
                }
            withTimeout(10.seconds) { isConnected.await() }
            action()
            delay(200.milliseconds)
            recorder.cancelAndJoin()
            RecordedMessage.parse(lines.asSequence())
        }

    /** TC-RT-01: what was recorded, published again and recorded once more. */
    private fun roundTrip(port: Int) =
        runBlocking {
            val payloads =
                Fixtures.tts.values.map { it.encodeToByteArray() } + byteArrayOf(0, -1, 10, 13) + ByteArray(0)
            val pauses = listOf(0, 40, 150, 5, 260, 90)
            val first =
                recording(port) {
                    val publisher = Publisher.open(HOST, port, isTls = false, login = null)
                    payloads.forEachIndexed { i, payload ->
                        delay(pauses[i % pauses.size].milliseconds)
                        publisher.publish("v3/app@ttn/devices/node-$i/up", payload)
                    }
                    publisher.close()
                }
            assertEquals(payloads.size, first.size)
            payloads.zip(first).forEach { (sent, recorded) -> assertContentEquals(sent, recorded.payload) }

            // A computer that is busy with something else delays a message now and then: three attempts
            assertTrue((1..3).any { largestShift(port, first) <= 50.milliseconds })
        }

    /** Publishes [first], which must come back the same, and tells how far a message was from its time. */
    private suspend fun largestShift(
        port: Int,
        first: List<RecordedMessage>,
    ): Duration {
        val second =
            recording(port) {
                val publisher = Publisher.open(HOST, port, isTls = false, login = null)
                play(messageSteps(first, null, publisher::publish), Pace())
                publisher.close()
            }
        assertEquals(first.map { it.topic }, second.map { it.topic })
        return first.zip(second).maxOf { (a, b) ->
            assertContentEquals(a.payload, b.payload)
            ((b.time - second[0].time) - (a.time - first[0].time)).absoluteValue
        }
    }

    @Test
    fun aRecordingComesBackTheSame() = FakeBroker(BrokerSettings()).use { roundTrip(it.port) }

    @Test
    fun aRecordingComesBackTheSameFromMosquitto() {
        val program =
            (
                System
                    .getenv(
                        "PATH",
                    ).split(":") + "/usr/sbin"
            ).map { File(it, "mosquitto") }.find { it.canExecute() }
        if (System.getenv("REQUIRE_MOSQUITTO") == null) assumeTrue("Mosquitto is not installed", program != null)
        val port = freePort()
        val settings =
            File(
                folder,
                "mosquitto.conf",
            ).apply { writeText("listener $port $HOST\nallow_anonymous true\n") }
        val mosquitto =
            ProcessBuilder(checkNotNull(program).path, "-c", settings.path)
                .redirectErrorStream(true)
                .redirectOutput(File(folder, "log"))
                .start()
        try {
            val isUp =
                (1..100).any {
                    Thread.sleep(50)
                    runCatching { Socket(HOST, port).close() }.isSuccess
                }
            assertTrue(isUp, File(folder, "log").readText())
            roundTrip(port)
        } finally {
            mosquitto.destroyForcibly().waitFor()
        }
    }

    @Test
    fun recordingEndsWhenTheServerRefusesTheLogin() =
        FakeBroker(BrokerSettings(login = "somebody" to "else")).use { broker ->
            runBlocking {
                val link = ReconnectingLink(MqttTransport(SystemClock), SystemClock)
                val end = withTimeout(10.seconds) { record(link, config(broker.port), Secret(""), { }) }
                assertEquals<LinkError>(LinkError.NotAuthorised, assertIs<LinkState.Failed>(end).error)
            }
        }

    @Test
    fun publishWithALogin() =
        FakeBroker(BrokerSettings(login = "somebody" to "secret")).use { broker ->
            runBlocking {
                Publisher.open(HOST, broker.port, isTls = false, login = "somebody" to Secret("secret")).close()
                assertFailsWith<Exception> { Publisher.open(HOST, broker.port, isTls = false, login = null) }
            }
            Unit
        }

    private fun recordingFile(): File =
        File(folder, "recording.jsonl").apply {
            val start = time("2020-01-01T00:00:00Z")
            val lines =
                (0..1).map {
                    val received = start + 500.milliseconds * it
                    val text = """{"n":$it,"received_at":"2020-01-01T00:00:0$it.000Z"}"""
                    RecordedMessage(received, "v3/app/devices/n/up", text.encodeToByteArray()).toLine()
                }
            writeText(lines.joinToString("\n"))
        }

    /** What the app sees: a broker and a receiver, both as if it happens now. */
    @Test
    fun localIsABrokerAndAReceiver() =
        runBlocking {
            val port = freePort()
            val track = File(folder, "track.gpx")
            track.writeText(
                """<gpx><trkpt lat="52" lon="5"><time>2020-01-01T00:00:00Z</time></trkpt>""" +
                    """<trkpt lat="53" lon="5"><time>2020-01-01T00:00:01Z</time></trkpt></gpx>""",
            )
            val out = ByteArrayOutputStream()
            val before = System.out
            System.setOut(PrintStream(out, true))
            var arrived = emptyList<RecordedMessage>()
            val start: EpochNanos
            try {
                val arguments = listOf("local", "--port", "$port", recordingFile().path, track.path)
                val tool = async(Dispatchers.IO) { replayTool().parse(arguments) }
                delay(300.milliseconds)
                start = SystemClock.now()
                assertEquals("", out.toString())
                arrived = recording(port) { withTimeout(20.seconds) { tool.await() } }
            } finally {
                System.setOut(before)
            }
            assertEquals(2, arrived.size)
            val moved =
                arrived.map {
                    time(
                        it.payload
                            .decodeToString()
                            .substringAfter("received_at\":\"")
                            .substringBefore('"'),
                    )
                }
            assertTrue(moved[0] - start in (-1).seconds..5.seconds, "${moved[0]}")
            assertEquals(1.seconds, moved[1] - moved[0])
            val positions = parseNmea(out.toString().lineSequence())
            // NMEA has hundredths of a second
            assertTrue((moved[0] - positions[0].time).absoluteValue < 10.milliseconds)
            assertEquals(1.seconds, positions[1].time - positions[0].time)
            assertTrue("\r\n" in out.toString())
        }

    @Test
    fun aProblemIsToldWithoutAStackTrace() {
        val file = recordingFile()
        val content = file.readText()
        val arguments = listOf("record", "--host", HOST, "--no-tls", "--topic", "a", file.path)
        assertTrue("exists" in assertFailsWith<CliktError> { replayTool().parse(arguments) }.message.orEmpty())
        assertEquals(content, file.readText())
        val wrong = File(folder, "wrong").apply { writeText("text") }
        val commands =
            listOf(
                listOf("publish", wrong.path),
                listOf("track", wrong.path),
                listOf("local", wrong.path),
                listOf("publish", "--port", "${freePort()}", file.path),
                listOf("publish", "--speed", "0", file.path),
                listOf("publish", "--rewrite", "a", file.path),
                listOf("record", "--host", HOST, File(folder, "new").path),
            )
        commands.forEach { assertFailsWith<CliktError>("$it") { replayTool().parse(it) } }
    }
}
