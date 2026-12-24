// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import com.hivemq.client.mqtt.mqtt3.Mqtt3Client
import nl.pe1mew.thingsmapper.testing.BrokerSettings
import nl.pe1mew.thingsmapper.testing.TestBroker
import org.junit.AssumptionViolatedException
import java.io.File
import java.io.IOException
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlin.io.path.createTempDirectory

/** The same with a real Mosquitto, where that is installed; CI requires it with `REQUIRE_MOSQUITTO`. */
class MosquittoTest : MqttContract() {
    override fun broker(settings: BrokerSettings): TestBroker {
        val program = program("mosquitto")
        if (program == null && System.getenv("REQUIRE_MOSQUITTO") == null) {
            throw AssumptionViolatedException("Mosquitto is not installed")
        }
        return Mosquitto(checkNotNull(program), settings)
    }

    companion object {
        fun program(name: String): String? =
            (System.getenv("PATH").split(File.pathSeparator) + "/usr/sbin")
                .map { File(it, name) }
                .firstOrNull { it.canExecute() }
                ?.path
    }
}

private class Mosquitto(
    private val program: String,
    settings: BrokerSettings,
) : TestBroker {
    private val folder = createTempDirectory("mosquitto").toFile()
    override val port = freePort()

    /** For [publish]: without TLS and without a login. */
    private val ownPort = freePort()
    private val process: MutableList<Process> = mutableListOf()

    init {
        val lines = mutableListOf("per_listener_settings true", "listener $ownPort 127.0.0.1", "allow_anonymous true")
        lines += "listener $port 127.0.0.1"
        settings.certificate?.let {
            lines += "certfile " + file("certificate.pem", it.certificatePem())
            lines += "keyfile " + file("key.pem", it.privateKeyPkcs8Pem())
        }
        lines += "allow_anonymous ${settings.login == null}"
        settings.login?.let { (user, password) ->
            val users = File(folder, "users").path
            val tool = checkNotNull(MosquittoTest.program("mosquitto_passwd"))
            check(ProcessBuilder(tool, "-b", "-c", users, user, password).start().waitFor() == 0)
            lines += "password_file $users"
        }
        file("mosquitto.conf", lines.joinToString("\n"))
        start()
    }

    private fun file(
        name: String,
        text: String,
    ): String = File(folder, name).apply { writeText(text) }.path

    override fun start() {
        val log = File(folder, "log")
        process +=
            ProcessBuilder(program, "-c", File(folder, "mosquitto.conf").path)
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.appendTo(log))
                .start()
        repeat(ATTEMPTS) {
            try {
                listOf(ownPort, port).forEach { Socket("127.0.0.1", it).close() }
                return
            } catch (_: IOException) {
                Thread.sleep(PAUSE)
            }
        }
        error("Mosquitto does not start: ${log.readText()}")
    }

    override fun stop() {
        process.forEach { if (!it.destroyForcibly().waitFor(PATIENCE, TimeUnit.SECONDS)) error("Mosquitto still runs") }
        process.clear()
    }

    override fun close() {
        stop()
        folder.deleteRecursively()
    }

    override fun publish(
        topic: String,
        payload: ByteArray,
    ) {
        val client =
            Mqtt3Client
                .builder()
                .serverHost("127.0.0.1")
                .serverPort(ownPort)
                .buildBlocking()
        client.connect()
        client
            .publishWith()
            .topic(topic)
            .payload(payload)
            .send()
        client.disconnect()
    }

    private companion object {
        const val ATTEMPTS = 100
        const val PAUSE = 50L
        const val PATIENCE = 5L

        fun freePort() = ServerSocket(0).use { it.localPort }
    }
}
