// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.ConnectionTest
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.InterfaceDeps
import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkPort
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NetworkSourceModule
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileFieldSpec
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.ReconnectingLink
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.mqttConfig
import nl.pe1mew.thingsmapper.format.tts.TtsV3Adapter
import nl.pe1mew.thingsmapper.testing.BrokerSettings
import nl.pe1mew.thingsmapper.testing.Fixtures
import nl.pe1mew.thingsmapper.testing.TestBroker
import okhttp3.tls.HeldCertificate
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

internal const val TOPIC = "v3/coverage-test@ttn/devices/mapper-1/up"
internal const val USER = "coverage-test@ttn"
internal val password = Secret("a password")

/** The time of this device. */
internal object SystemClock : Clock {
    override fun now() = EpochNanos(System.currentTimeMillis() * 1_000_000)

    override fun monotonicNanos(): Long = System.nanoTime()
}

/** Real connections to a broker, a made-up one or Mosquitto (TC-IN-09 to 13). */
abstract class MqttContract {
    protected abstract fun broker(settings: BrokerSettings): TestBroker

    protected val authority: HeldCertificate = authority("Lab authority")

    protected fun authority(name: String): HeldCertificate =
        HeldCertificate
            .Builder()
            .commonName(name)
            .certificateAuthority(0)
            .build()

    /** For the broker at `localhost`, unless it has another [name]; [from] and [until] count from now. */
    protected fun certificate(
        name: String = "localhost",
        from: Duration = (-1).days,
        until: Duration = 1.days,
    ): HeldCertificate {
        val now = System.currentTimeMillis()
        return HeldCertificate
            .Builder()
            .commonName(name)
            .addSubjectAlternativeName(name)
            .validityInterval(now + from.inWholeMilliseconds, now + until.inWholeMilliseconds)
            .signedBy(authority)
            .build()
    }

    protected fun TestBroker.config(
        tls: Boolean = true,
        host: String = "localhost",
        ca: String? = authority.certificatePem(),
    ) = LinkConfig(host, port, tls, listOf(TOPIC), USER, ca.takeIf { tls }, insecureAcknowledged = !tls)

    protected fun link(
        systemAuthorities: File? = null,
        timeout: Duration = 5.seconds,
    ): LinkPort = ReconnectingLink(MqttTransport(SystemClock, Certificates(systemAuthorities), timeout), SystemClock)

    /** In real time, for at most ten seconds. */
    protected fun onBroker(
        settings: BrokerSettings = BrokerSettings(certificate(), USER to "a password"),
        test: suspend CoroutineScope.(TestBroker) -> Unit,
    ) = runBlocking(Dispatchers.Default) {
        broker(settings).use { broker ->
            withTimeout(10.seconds) {
                coroutineScope {
                    test(broker)
                    coroutineContext.cancelChildren()
                }
            }
        }
    }

    protected fun CoroutineScope.connect(
        link: LinkPort,
        config: LinkConfig,
        secret: Secret = password,
    ) = launch { link.connect(config, secret) }

    protected suspend fun LinkPort.connected() = state.first { it == LinkState.Connected }

    protected suspend fun LinkPort.fails() = assertIs<LinkState.Backoff>(state.first { it is LinkState.Backoff }).error

    /** TC-IN-09. */
    @Test
    fun messagesArriveOverTls() =
        onBroker { broker ->
            val link = link()
            connect(link, broker.config())
            link.connected()
            val sent = Fixtures.tts.values.map { it.encodeToByteArray() } + Random.nextBytes(200_000)
            val before = SystemClock.now()
            sent.forEach { broker.publish(TOPIC, it) }
            val arrived = link.messages.take(sent.size).toList()
            sent.zip(arrived).forEach { (expected, message) -> assertContentEquals(expected, message.payload) }
            assertTrue(arrived.all { it.topic == TOPIC && it.receivedAt in before..SystemClock.now() })
            link.disconnect()
            assertEquals(LinkState.Disconnected, link.state.value)
        }

    /** TC-IN-11. */
    @Test
    fun aWrongPasswordIsFinal() =
        onBroker { broker ->
            val link = link()
            // Returns by itself: it does not try again
            link.connect(broker.config(), Secret("another"))
            assertEquals<LinkState>(LinkState.Failed(LinkError.NotAuthorised), link.state.value)
        }

    /** TC-IN-10; the pauses are in `ReconnectingLinkTest`. */
    @Test
    fun itComesBackWithTheBroker() =
        onBroker { broker ->
            val link = link()
            connect(link, broker.config())
            repeat(2) { round ->
                link.connected()
                broker.publish(TOPIC, byteArrayOf(round.toByte()))
                assertContentEquals(byteArrayOf(round.toByte()), link.messages.first().payload)
                broker.stop()
                link.fails()
                broker.start()
            }
            link.connected()
        }

    /** TC-IN-13: a private authority that nobody told the app about. */
    @Test
    fun anUnknownAuthorityIsShown() =
        onBroker { broker ->
            val link = link()
            connect(link, broker.config(ca = null))
            assertEquals<LinkError>(LinkError.Certificate("CN=localhost", "CN=Lab authority"), link.fails())
            link.state.first { it is LinkState.Backoff && it.attempt == 2 }
        }

    /** TC-IN-13: the authority stands in the list of the system only. */
    @Test
    fun theListOfTheSystemCounts() =
        onBroker { broker ->
            val list = File.createTempFile("ca-certificates", ".crt")
            list.writeText(authority("Another authority").certificatePem() + authority.certificatePem())
            val link = link(systemAuthorities = list)
            connect(link, broker.config(ca = null))
            link.connected()
            list.delete()
        }

    /** With an authority of its own a profile believes that one and those of the platform, not everybody. */
    @Test
    fun anotherAuthorityDoesNotHelp() =
        onBroker { broker ->
            val link = link()
            connect(link, broker.config(ca = authority("Another authority").certificatePem()))
            assertIs<LinkError.Certificate>(link.fails())
        }

    /** The certificate is good, but it is that of another server. */
    @Test
    fun aCertificateForAnotherNameIsRefused() =
        onBroker(BrokerSettings(certificate("other.example"))) { broker ->
            val link = link()
            connect(link, broker.config())
            assertEquals<LinkError>(LinkError.Certificate("CN=other.example", "CN=Lab authority"), link.fails())
        }

    /** TC-IN-13: what a clock that is behind sees, and one that is far ahead. */
    @Test
    fun aCertificateCountsInItsTimeOnly() {
        listOf(certificate(from = 1.days, until = 2.days), certificate(from = (-2).days, until = (-1).days)).forEach {
            onBroker(BrokerSettings(it)) { broker ->
                val link = link()
                connect(link, broker.config())
                assertIs<LinkError.Certificate>(link.fails())
            }
        }
    }

    /** TC-IN-13: a Pi without a battery for its clock, until the time comes from the network or the receiver. */
    @Test
    fun itConnectsOnceTheTimeIsRight() =
        onBroker(BrokerSettings(certificate(from = 2.seconds))) { broker ->
            val link = link()
            connect(link, broker.config())
            assertIs<LinkError.Certificate>(link.fails())
            link.connected()
        }

    @Test
    fun aBrokerWithoutTlsAndWithoutUsers() =
        onBroker(BrokerSettings()) { broker ->
            val link = link()
            connect(link, broker.config(tls = false).copy(username = null), Secret(""))
            link.connected()
            broker.publish(TOPIC, byteArrayOf(1))
            assertEquals(TOPIC, link.messages.first().topic)
        }

    /** FDS-1.1. */
    @Test
    fun theTopicsChangeWhileItIsConnected() =
        onBroker { broker ->
            val link = link()
            connect(link, broker.config())
            link.connected()
            val other = TOPIC.replace("mapper-1", "mapper-2")
            link.changeTopics(listOf(other))
            val arrived = launchCollecting(link)
            while (arrived.takeLast(2) != listOf(other, other)) {
                listOf(TOPIC, other).forEach { broker.publish(it, byteArrayOf(1)) }
                delay(20)
            }
            val before = arrived.size
            repeat(5) { listOf(TOPIC, other).forEach { broker.publish(it, byteArrayOf(1)) } }
            while (arrived.size < before + 5) delay(5)
            assertEquals(setOf(other), arrived.drop(before).toSet())
        }

    private val source =
        object : NetworkSourceModule {
            override val id = InterfaceId("source-test")
            override val adapter = TtsV3Adapter
            override val fields = ProfileFieldSpec(NetworkServerType.TTS_V3, emptyList())

            override fun config(profile: Profile) = adapter.mqttConfig(profile, TtsV3Adapter.username(profile))

            override fun link(deps: InterfaceDeps): LinkPort = ReconnectingLink(deps.mqtt, deps.clock)
        }

    /** TC-PR-06: what the screen shows of a profile that is tried. */
    @Test
    fun aProfileIsTried() =
        onBroker { broker ->
            val profile =
                Profile(
                    ProfileId("p"),
                    "Test",
                    NetworkServerType.TTS_V3,
                    "localhost",
                    broker.port,
                    caCertificate = authority.certificatePem(),
                    applicationId = "coverage-test",
                    tenantId = "ttn",
                )
            val transport = MqttTransport(SystemClock, Certificates(null), 5.seconds)
            val test = ConnectionTest(source, InterfaceDeps(SystemClock, transport, EpochNanos(0)))
            assertEquals<LinkError?>(LinkError.NotAuthorised, test.run(profile, Secret("another")).last().failure)
            val unknown = test.run(profile.copy(caCertificate = null), password).last().failure
            assertIs<LinkError.Certificate>(unknown)
            val payload =
                Fixtures.tts.values.map { it.encodeToByteArray() }.first {
                    TtsV3Adapter.parse(RawMessage(TOPIC, it, SystemClock.now()), profile) is ParseResult.Parsed
                }
            val heard =
                test
                    .run(profile, password)
                    .onEach { if (it.link == LinkState.Connected && it.nodes.isEmpty()) broker.publish(TOPIC, payload) }
                    .first { it.nodes.isNotEmpty() }
            assertEquals(1, heard.nodes.single().uplinks)
            assertTrue(
                heard.nodes
                    .single()
                    .gateways
                    .isNotEmpty(),
            )
        }

    private fun CoroutineScope.launchCollecting(link: LinkPort): List<String?> {
        val topics = CopyOnWriteArrayList<String?>()
        launch { link.messages.collect { topics += it.topic } }
        return topics
    }
}
