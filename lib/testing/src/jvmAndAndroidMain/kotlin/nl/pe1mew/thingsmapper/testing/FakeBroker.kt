// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

@file:Suppress("MagicNumber") // MQTT is made of them

package nl.pe1mew.thingsmapper.testing

import okhttp3.tls.HandshakeCertificates
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import javax.net.ssl.SSLSocket
import kotlin.concurrent.thread

/**
 * As much of MQTT 3.1.1 as the tests and the replay tool need, for this computer only; it can also refuse
 * what Mosquitto takes.
 */
public class FakeBroker(
    private val settings: BrokerSettings,
) : TestBroker {
    public class Login internal constructor(
        public val protocol: Int,
        public val isClean: Boolean,
        public val keepAlive: Int,
        public val clientId: String,
        public val user: String?,
        public val password: String?,
    )

    private class Client(
        val plain: Socket,
        val socket: Socket,
        val output: DataOutputStream,
    ) {
        val topics = CopyOnWriteArrayList<String>()

        @Synchronized
        fun send(
            type: Int,
            body: ByteArray,
        ) {
            output.writeByte(type)
            var rest = body.size
            do {
                val digit = rest % 128
                rest /= 128
                output.writeByte(if (rest > 0) digit or 128 else digit)
            } while (rest > 0)
            output.write(body)
            output.flush()
        }
    }

    private val clients = CopyOnWriteArrayList<Client>()
    private val accepted = CopyOnWriteArrayList<Login>()

    /** Also those that were refused. */
    public val logins: List<Login> get() = accepted
    public val topics: List<String> get() = clients.flatMap { it.topics }

    /** With another number than 0 it refuses every login, such as 3 for a server that is not available. */
    @Volatile
    public var answer: Int = 0

    /** How long it thinks about a login, in milliseconds. */
    @Volatile
    public var patience: Long = 0L

    /** How many logins it has accepted, one at a time. */
    @Volatile
    public var admitted: Int = 0
        private set

    /** How many are connected now. */
    public val guests: Int get() = clients.size

    @Volatile
    public var refusedTopic: String? = null

    private var server = ServerSocket()
    override val port: Int

    init {
        open(settings.port)
        port = server.localPort
    }

    private fun open(port: Int) {
        server = ServerSocket()
        server.reuseAddress = true
        server.bind(InetSocketAddress("127.0.0.1", port))
        val listening = server
        thread(isDaemon = true) {
            try {
                while (true) listening.accept().let { thread(isDaemon = true) { serve(it) } }
            } catch (_: IOException) {
                // It was stopped
            }
        }
    }

    override fun start(): Unit = open(port)

    override fun stop() {
        server.close()
        clients.forEach { it.socket.close() }
        clients.clear()
    }

    override fun publish(
        topic: String,
        payload: ByteArray,
    ) {
        val name = topic.encodeToByteArray()
        val body = byteArrayOf((name.size shr 8).toByte(), name.size.toByte()) + name + payload
        clients.filter { client -> client.topics.any { matches(it, topic) } }.forEach { it.send(0x30, body) }
    }

    private fun serve(plain: Socket) {
        try {
            val socket = settings.certificate?.let { secure(plain) } ?: plain
            val client = Client(plain, socket, DataOutputStream(socket.getOutputStream()))
            val input = DataInputStream(socket.getInputStream())
            while (true) answer(client, input.readUnsignedByte(), ByteArray(length(input)).also(input::readFully))
        } catch (_: IOException) {
            clients.removeIf { it.plain === plain }
            plain.close()
        }
    }

    private fun secure(plain: Socket): Socket {
        val own = HandshakeCertificates.Builder().heldCertificate(settings.certificate!!).build()
        val socket = own.sslContext().socketFactory.createSocket(plain, "127.0.0.1", port, true) as SSLSocket
        socket.useClientMode = false
        socket.startHandshake()
        return socket
    }

    private fun answer(
        client: Client,
        type: Int,
        body: ByteArray,
    ) {
        val input = DataInputStream(body.inputStream())
        when (type shr 4) {
            CONNECT -> {
                welcome(client, login(input))
            }

            // Without a confirmation: whoever publishes here asks for none
            PUBLISH -> {
                publish(input.readUTF(), input.readBytes())
            }

            SUBSCRIBE -> {
                subscribe(client, input)
            }

            UNSUBSCRIBE -> {
                val id = body.copyOf(2)
                input.readUnsignedShort()
                while (input.available() > 0) client.topics -= input.readUTF()
                client.send(0xb0, id)
            }

            PING -> {
                client.send(0xd0, byteArrayOf())
            }

            DISCONNECT -> {
                throw IOException("the client left")
            }
        }
    }

    private fun welcome(
        client: Client,
        login: Login,
    ) {
        accepted += login
        Thread.sleep(patience)
        val isKnown = settings.login?.let { it == login.user to login.password } ?: true
        val code = if (isKnown) answer else BAD_LOGIN
        if (code == 0) {
            clients += client
            admitted++
        }
        client.send(0x20, byteArrayOf(0, code.toByte()))
        if (code != 0) throw IOException("refused")
    }

    private fun subscribe(
        client: Client,
        input: DataInputStream,
    ) {
        val id = input.readUnsignedShort()
        var codes = byteArrayOf()
        while (input.available() > 0) {
            val topic = input.readUTF()
            input.readByte()
            if (topic != refusedTopic) client.topics += topic
            codes += if (topic == refusedTopic) REFUSED else 0
        }
        client.send(0x90, byteArrayOf((id shr 8).toByte(), id.toByte()) + codes)
    }

    private fun login(input: DataInputStream): Login {
        input.readUTF()
        val protocol = input.readUnsignedByte()
        val flags = input.readUnsignedByte()
        val keepAlive = input.readUnsignedShort()
        val id = input.readUTF()
        val user = if (flags and 0x80 != 0) input.readUTF() else null
        val password = if (flags and 0x40 != 0) input.readUTF() else null
        return Login(protocol, flags and 2 != 0, keepAlive, id, user, password)
    }

    private companion object {
        const val CONNECT = 1
        const val PUBLISH = 3
        const val SUBSCRIBE = 8
        const val UNSUBSCRIBE = 10
        const val PING = 12
        const val DISCONNECT = 14
        const val BAD_LOGIN = 4
        const val REFUSED = 0x80.toByte()
    }
}

/** Whether somebody listens to [topic] now. */
public fun FakeBroker.hasListener(topic: String): Boolean = topics.any { matches(it, topic) }

private fun matches(
    filter: String,
    topic: String,
): Boolean {
    val parts = topic.split('/')
    val wanted = filter.split('/')
    if (wanted.last() == "#") return wanted.dropLast(1).zip(parts).all { (a, b) -> a == "+" || a == b }
    return parts.size == wanted.size && wanted.zip(parts).all { (a, b) -> a == "+" || a == b }
}

private fun length(input: DataInputStream): Int {
    var length = 0
    var factor = 1
    do {
        val digit = input.readUnsignedByte()
        length += (digit and 127) * factor
        factor *= 128
    } while (digit and 128 != 0)
    return length
}
