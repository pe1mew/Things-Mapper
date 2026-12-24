// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import com.hivemq.client.mqtt.MqttClientTransportConfig
import com.hivemq.client.mqtt.MqttGlobalPublishFilter
import com.hivemq.client.mqtt.datatypes.MqttQos
import com.hivemq.client.mqtt.datatypes.MqttTopicFilter
import com.hivemq.client.mqtt.exceptions.MqttClientStateException
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient
import com.hivemq.client.mqtt.mqtt3.Mqtt3Client
import com.hivemq.client.mqtt.mqtt3.message.subscribe.Mqtt3Subscription
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.future.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.LinkConnection
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkFailure
import nl.pe1mew.thingsmapper.core.LinkTransport
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.Secret
import java.io.File
import java.util.concurrent.CompletionStage
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** MQTT 3.1.1 (TDS-6.1): the only version of The Things Stack, and every broker of ChirpStack knows it. */
public class MqttTransport internal constructor(
    private val clock: Clock,
    private val certificates: Certificates,
    private val timeout: Duration,
) : LinkTransport {
    public constructor(clock: Clock) : this(clock, Certificates(File(SYSTEM_AUTHORITIES)), TIMEOUT)

    override suspend fun open(
        config: LinkConfig,
        secret: Secret,
        receive: (RawMessage) -> Unit,
    ): LinkConnection {
        val loss = CompletableDeferred<LinkError.Transient>()
        val isWanted = AtomicBoolean(true)
        val trust = if (config.tls) certificates.trust(config.caCertificate) else null
        val client = client(config, trust, loss, isWanted)
        client.publishes(MqttGlobalPublishFilter.ALL) {
            receive(RawMessage(it.topic.toString(), it.payloadAsBytes, clock.now()))
        }
        val connection = MqttConnection(client, loss, isWanted)
        var isOpen = false
        try {
            connection.ask { login(client, config, secret) }
            isOpen = true
        } finally {
            // Also when whoever asked does not wait any longer
            if (!isOpen) withContext(NonCancellable) { connection.close() }
        }
        return connection
    }

    private fun client(
        config: LinkConfig,
        trust: RecordingTrust?,
        loss: CompletableDeferred<LinkError.Transient>,
        isWanted: AtomicBoolean,
    ): Mqtt3AsyncClient {
        val milliseconds = timeout.inWholeMilliseconds
        // TLS belongs in here: the builder of the client forgets it when it gets a transport of its own
        val transport =
            MqttClientTransportConfig
                .builder()
                // Without the brackets of an IPv6 address
                .serverHost(config.host.removeSurrounding("[", "]"))
                .serverPort(config.port)
                .socketConnectTimeout(milliseconds, TimeUnit.MILLISECONDS)
                .mqttConnectTimeout(milliseconds, TimeUnit.MILLISECONDS)
        trust?.let {
            // The name of the server is checked too: that is what the library does unless told otherwise
            transport
                .sslConfig()
                .trustManagerFactory(it.factory)
                .handshakeTimeout(milliseconds, TimeUnit.MILLISECONDS)
                .applySslConfig()
        }
        var client: Mqtt3AsyncClient? = null
        return Mqtt3Client
            .builder()
            .identifier("thingsmapper-" + List(ID_LENGTH) { ID_CHARACTERS.random() }.joinToString(""))
            .transportConfig(transport.build())
            .addDisconnectedListener { loss.complete(transient(it.cause, trust?.rejected)) }
            // A login that has begun cannot be called back: it may still succeed when nobody waits for it any more
            .addConnectedListener { if (!isWanted.get()) client?.disconnect() }
            .buildAsync()
            .also { client = it }
    }

    private fun login(
        client: Mqtt3AsyncClient,
        config: LinkConfig,
        secret: Secret,
    ): CompletionStage<*> {
        val login = client.connectWith().cleanSession(true).keepAlive(KEEP_ALIVE)
        config.username?.let {
            login
                .simpleAuth()
                .username(
                    it,
                ).password(secret.reveal().encodeToByteArray())
                .applySimpleAuth()
        }
        return login.send()
    }

    private companion object {
        /** Where Debian keeps the authorities that its administrator trusts. */
        const val SYSTEM_AUTHORITIES = "/etc/ssl/certs/ca-certificates.crt"
        val TIMEOUT = 10.seconds
        const val KEEP_ALIVE = 30
        const val ID_LENGTH = 8
        const val ID_CHARACTERS = "abcdefghijklmnopqrstuvwxyz234567"
    }
}

private class MqttConnection(
    private val client: Mqtt3AsyncClient,
    private val loss: CompletableDeferred<LinkError.Transient>,
    private val isWanted: AtomicBoolean,
) : LinkConnection {
    override suspend fun subscribe(topics: Set<String>) {
        val subscriptions =
            topics.map {
                Mqtt3Subscription
                    .builder()
                    .topicFilter(it)
                    .qos(AT_MOST_ONCE)
                    .build()
            }
        ask { client.subscribeWith().addSubscriptions(subscriptions).send() }
    }

    override suspend fun unsubscribe(topics: Set<String>) {
        ask {
            client
                .unsubscribeWith()
                .addTopicFilters(topics.map { MqttTopicFilter.of(it) })
                .send()
        }
    }

    override suspend fun awaitLoss(): LinkError.Transient = loss.await()

    override suspend fun close() {
        isWanted.set(false)
        withTimeoutOrNull(CLOSING) {
            try {
                client.disconnect().await()
            } catch (_: MqttClientStateException) {
                // It is closed already, or not open yet: then it closes as soon as it is
            }
        }
    }

    /** Waits for the answer of the broker, and says why there is none in the words of the app. */
    @Suppress("TooGenericExceptionCaught") // The library passes on whatever the network and TLS throw
    suspend fun ask(question: () -> CompletionStage<*>) {
        try {
            question().await()
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            throw LinkFailure(transient(e, null))
        } catch (e: Exception) {
            // When the connection is gone, the reason of that is the better one
            throw LinkFailure(terminal(e) ?: withTimeoutOrNull(CLOSING) { loss.await() } ?: transient(e, null))
        }
    }

    private companion object {
        val AT_MOST_ONCE = MqttQos.AT_MOST_ONCE
        val CLOSING = 1.seconds
    }
}
