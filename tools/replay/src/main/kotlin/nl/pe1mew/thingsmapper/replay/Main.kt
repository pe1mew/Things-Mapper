// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.replay

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.NoOpCliktCommand
import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.optional
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.help
import com.github.ajalt.clikt.parameters.options.multiple
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.options.validate
import com.github.ajalt.clikt.parameters.types.double
import com.github.ajalt.clikt.parameters.types.file
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.path
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.ReconnectingLink
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.net.MqttTransport
import nl.pe1mew.thingsmapper.testing.BrokerSettings
import nl.pe1mew.thingsmapper.testing.FakeBroker
import nl.pe1mew.thingsmapper.testing.RecordedMessage
import nl.pe1mew.thingsmapper.testing.hasListener
import java.io.File
import java.io.IOException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import kotlin.time.Duration.Companion.milliseconds

private const val PASSWORD = "REPLAY_PASSWORD"
private const val MQTT = 1883
private const val MQTT_TLS = 8883
private const val NO_UPLOADS =
    "Replayed messages must never reach ttnmapper.org: switch contributing off in the app, or let it upload to a stub."
private val LOOK_AGAIN = 100.milliseconds

fun main(args: Array<String>) = replayTool().main(args)

internal fun replayTool(): CliktCommand =
    NoOpCliktCommand(name = "thingsmapper-replay").subcommands(Record(), Publish(), Track(), Local())

/** Messages for the user go to stderr: stdout can be the port of a receiver. */
private abstract class ReplayCommand(
    name: String,
    private val explanation: String,
) : CliktCommand(name) {
    override fun help(context: Context): String = explanation

    protected fun say(text: String) = echo(text, err = true)

    protected fun readRecording(file: File): List<RecordedMessage> =
        orError {
            file.useLines { RecordedMessage.parse(it) }.also { require(it.isNotEmpty()) { "$file has no messages" } }
        }

    protected fun readTrack(file: File): List<Sentences> = orError { file.inputStream().use(::parseTrack) }

    /** A problem of the file or the broker is no fault of the program: no stack trace. */
    @Suppress("TooGenericExceptionCaught") // The MQTT and XML libraries have exceptions of their own
    protected inline fun <T> orError(action: () -> T): T =
        try {
            action()
        } catch (e: CliktError) {
            throw e
        } catch (e: Exception) {
            throw CliktError(e.message ?: e.toString(), e)
        }

    /** From the environment or typed by hand, never from the command line, which other users can see. */
    protected fun password(user: String?): Secret {
        if (user == null) return Secret("")
        val typed =
            System.getenv(PASSWORD) ?: System.console()?.readPassword("Password of %s: ", user)?.concatToString()
        return Secret(typed ?: throw CliktError("no password: set $PASSWORD"))
    }
}

private class PaceOptions : OptionGroup() {
    private val speed by option("--speed")
        .double()
        .default(1.0)
        .help("how many times as fast")
        .validate { require(it > 0 && it.isFinite()) { "must be more than 0" } }
    private val loop by option("--loop").flag().help("start again at the end, until Ctrl-C")

    fun pace(isMoved: Boolean) = Pace(speed, loop, isMoved)
}

private class Record :
    ReplayCommand("record", "Writes the messages of a network server to a new file, until Ctrl-C.") {
    private val host by option("--host").required()
    private val port by option("--port").int().help("default: $MQTT_TLS, or $MQTT without TLS")
    private val noTls by option("--no-tls").flag().help("others can read along")
    private val ca by option("--ca").file(mustExist = true, canBeDir = false).help("certificate authority, PEM")
    private val user by option("--user").help("the password comes from $PASSWORD, or is asked for")
    private val topics by option("--topic").multiple(required = true).help("may be given more than once")
    private val output by argument("file").path()

    override fun run() {
        say("The recording will contain the ids of your nodes and gateways and their positions. Do not publish it.")
        val config =
            LinkConfig(
                host = host,
                port = port ?: if (noTls) MQTT else MQTT_TLS,
                tls = !noTls,
                topics = topics,
                username = user,
                caCertificate = ca?.readText(),
                insecureAcknowledged = noTls,
            )
        val secret = password(user)
        val writer =
            try {
                Files.newBufferedWriter(output, StandardOpenOption.CREATE_NEW)
            } catch (e: FileAlreadyExistsException) {
                throw CliktError("${e.message} exists already", e)
            } catch (e: IOException) {
                throw CliktError("cannot write $output: $e", e)
            }
        writer.use { file ->
            var count = 0
            val write = { line: String ->
                file.write(line + "\n")
                // Ctrl-C ends the program at once
                file.flush()
                say("message ${++count}")
            }
            val link = ReconnectingLink(MqttTransport(SystemClock), SystemClock)
            val end = runBlocking { record(link, config, secret, write) { say("$it") } }
            if (end is LinkState.Failed) throw CliktError("${end.error}")
        }
    }
}

/** `old=new`, for the start of a topic. */
private fun ReplayCommand.rewriteOption() =
    option("--rewrite", metavar = "old=new")
        .convert { text ->
            if ('=' !in text) fail("$text is not old=new")
            Rewrite(text.substringBefore('='), text.substringAfter('='))
        }.help("another start for the topics")

private class Publish : ReplayCommand("publish", "Sends a recording to a broker, at the pace of the recording.") {
    private val host by option("--host").default("127.0.0.1")
    private val port by option("--port").int().help("default: $MQTT, or $MQTT_TLS with TLS")
    private val tls by option("--tls").flag()
    private val user by option("--user").help("the password comes from $PASSWORD, or is asked for")
    private val rewrite by rewriteOption()
    private val now by option("--now").flag().help("move the times in the messages, as if they are sent now")
    private val pace by PaceOptions()
    private val recording by argument("recording").file(mustExist = true, canBeDir = false)

    override fun run() {
        val messages = readRecording(recording)
        say(NO_UPLOADS)
        val login = user?.let { it to password(it) }
        orError {
            runBlocking {
                val publisher = Publisher.open(host, port ?: if (tls) MQTT_TLS else MQTT, tls, login)
                say("${messages.size} messages")
                play(messageSteps(messages, rewrite, publisher::publish), pace.pace(now))
                publisher.close()
            }
        }
    }
}

/** Ends when nobody reads any longer. */
private fun writeSentence(sentence: String) {
    print(sentence + "\r\n")
    if (System.out.checkError()) throw IOException("nobody reads the track any longer")
}

private class Track :
    ReplayCommand("track", "Writes a track (GPX 1.1 or NMEA) to stdout as the sentences of a receiver.") {
    private val now by option("--now").flag().help("move the times, as if it happens now")
    private val pace by PaceOptions()
    private val file by argument("track").file(mustExist = true, canBeDir = false)

    override fun run() {
        val sentences = readTrack(file)
        orError { runBlocking { play(trackSteps(sentences, ::writeSentence), pace.pace(now)) } }
    }
}

private class Local :
    ReplayCommand(
        "local",
        "Is a broker on this computer that sends a recording as if it happens now, once the app listens; " +
            "the track that belongs to it goes to stdout.",
    ) {
    private val port by option("--port").int().default(MQTT)
    private val rewrite by rewriteOption()
    private val pace by PaceOptions()
    private val recording by argument("recording").file(mustExist = true, canBeDir = false)
    private val track by argument("track").file(mustExist = true, canBeDir = false).optional()

    override fun run() {
        val messages = readRecording(recording)
        val sentences = track?.let(::readTrack).orEmpty()
        val topics = messages.map { rewrite?.apply(it.topic) ?: it.topic }.distinct()
        say(NO_UPLOADS)
        orError {
            FakeBroker(BrokerSettings(port = port)).use { broker ->
                say(
                    "Waiting on 127.0.0.1:$port, without TLS, for who listens to one of:\n  ${topics.joinToString(
                        "\n  ",
                    )}",
                )
                runBlocking {
                    while (topics.none(broker::hasListener)) delay(LOOK_AGAIN)
                    say("${messages.size} messages and ${sentences.size} positions")
                    val steps =
                        messageSteps(messages, rewrite) { topic, payload -> broker.publish(topic, payload) } +
                            trackSteps(sentences, ::writeSentence)
                    play(steps, pace.pace(isMoved = true))
                }
            }
        }
    }
}
