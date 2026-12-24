// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.replay

import com.hivemq.client.mqtt.datatypes.MqttQos
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient
import com.hivemq.client.mqtt.mqtt3.Mqtt3Client
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.await
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.LinkPort
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.testing.RecordedMessage
import java.util.UUID

/** Writes what arrives to [write], a line for each message, until it is cancelled; returns the state when it fails. */
suspend fun record(
    link: LinkPort,
    config: LinkConfig,
    secret: Secret,
    write: (String) -> Unit,
    show: (LinkState) -> Unit = {},
): LinkState =
    coroutineScope {
        val writing =
            launch {
                link.messages.collect { raw ->
                    write(RecordedMessage(raw.receivedAt, raw.topic.orEmpty(), raw.payload).toLine())
                }
            }
        val showing = launch { link.state.collect { show(it) } }
        link.connect(config, secret)
        val end = link.state.value
        writing.cancelAndJoin()
        showing.cancelAndJoin()
        end
    }

/** Sends messages to a broker, each at most once: a second copy would be no replay. */
class Publisher private constructor(
    private val client: Mqtt3AsyncClient,
) {
    suspend fun publish(
        topic: String,
        payload: ByteArray,
    ) {
        client
            .publishWith()
            .topic(topic)
            .qos(MqttQos.AT_MOST_ONCE)
            .payload(payload)
            .send()
            .await()
    }

    suspend fun close() {
        client.disconnect().await()
    }

    companion object {
        suspend fun open(
            host: String,
            port: Int,
            isTls: Boolean,
            login: Pair<String, Secret>?,
        ): Publisher {
            val builder =
                Mqtt3Client
                    .builder()
                    .identifier("replay-" + UUID.randomUUID().toString().take(ID_LENGTH))
                    .serverHost(host)
                    .serverPort(port)
            if (isTls) builder.sslWithDefaultConfig()
            val client = builder.buildAsync()
            val connect = client.connectWith()
            login?.let { (user, secret) ->
                connect
                    .simpleAuth()
                    .username(user)
                    .password(secret.reveal().encodeToByteArray())
                    .applySimpleAuth()
            }
            connect.send().await()
            return Publisher(client)
        }

        private const val ID_LENGTH = 8
    }
}
