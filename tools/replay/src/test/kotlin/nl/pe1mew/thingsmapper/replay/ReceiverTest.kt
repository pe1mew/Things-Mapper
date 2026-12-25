// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.replay

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.InterfaceDeps
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.core.SourceStatus
import nl.pe1mew.thingsmapper.net.MqttTransport
import nl.pe1mew.thingsmapper.position.serial.PositionSerialModule
import org.junit.Assume.assumeTrue
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/** TC-RT-02: a track goes through a serial port into the module that reads a receiver. */
class ReceiverTest {
    /** What `socat` does in the manual of this tool: its input comes out of the port with the name of the argument. */
    private val port =
        """
        import os, pty, sys, tty
        own, port = pty.openpty()
        tty.setraw(port)
        os.symlink(os.ttyname(port), sys.argv[1])
        print("ready")
        while data := os.read(0, 1024):
            os.write(own, data)
        """.trimIndent()

    private val gpx =
        """
        <gpx version="1.1" xmlns="http://www.topografix.com/GPX/1/1"><trk><trkseg>
        <trkpt lat="52.0861" lon="5.1187"><ele>4.2</ele><time>2026-12-23T14:32:04Z</time></trkpt>
        <trkpt lat="52.0862" lon="5.1189"><ele>4.4</ele><time>2026-12-23T14:32:05Z</time></trkpt>
        <trkpt lat="-33.5" lon="-70.25"><time>2026-12-23T14:32:06.5Z</time></trkpt>
        </trkseg></trk></gpx>
        """.trimIndent()

    @Test
    fun aTrackComesBackAsPositions() {
        assumeTrue("Windows has no pseudo-terminals", File("/dev/ptmx").exists())
        val folder = Files.createTempDirectory("receiver").toFile()
        val name = folder.resolve("port").path
        val python =
            ProcessBuilder(
                "python3",
                "-u",
                "-c",
                port,
                name,
            ).redirectError(ProcessBuilder.Redirect.INHERIT).start()
        try {
            assertEquals("ready", python.inputReader().readLine())
            val track = parseTrack(gpx.byteInputStream())
            val deps = InterfaceDeps(SystemClock, MqttTransport(SystemClock), EpochNanos(0))
            val source = PositionSerialModule.source(ReceiverPort(name), deps)
            val fixes =
                runBlocking {
                    withTimeout(20.seconds) {
                        val read = async { source.fixes.take(track.size).toList() }
                        source.start()
                        source.status.first { it == SourceStatus.Running }
                        val steps =
                            trackSteps(track) { line ->
                                python.outputStream.write("$line\r\n".toByteArray())
                                python.outputStream.flush()
                            }
                        play(steps, Pace())
                        read.await().also { source.stop() }
                    }
                }
            assertEquals(track.map { it.time }, fixes.map { it.time })
            val places = listOf(52.0861 to 5.1187, 52.0862 to 5.1189, -33.5 to -70.25)
            places.zip(fixes).forEach { (place, fix) ->
                assertEquals(place.first, fix.lat, 1e-6)
                assertEquals(place.second, fix.lon, 1e-6)
            }
            assertEquals(listOf(4.2, 4.4, null), fixes.map { it.alt })
            assertEquals(0, source.faulty.value)
        } finally {
            python.destroyForcibly()
            folder.deleteRecursively()
        }
    }
}
