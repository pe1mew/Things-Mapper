// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.serial

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.PositionSource
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.SourceStatus
import org.junit.Assume.assumeTrue
import java.io.File
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private object SystemClock : Clock {
    override fun now(): EpochNanos = EpochNanos(System.currentTimeMillis() * 1_000_000)

    override fun monotonicNanos(): Long = System.nanoTime()
}

/**
 * TC-PO-06 with a real port, a pseudo-terminal: it opens, reads, has the lock, comes back, and is never written to.
 * Python makes the port, because Java cannot.
 */
class SerialPortTest {
    private val folder = Files.createTempDirectory("port").toFile()
    private val name = folder.resolve("receiver")
    private val running = mutableListOf<Process>()

    private inner class Python(
        script: String,
    ) {
        val process: Process =
            ProcessBuilder("python3", "-u", "-c", script.trimIndent(), name.path)
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .start()
                .also(running::add)

        init {
            assertEquals("ready", process.inputReader().readLine())
        }

        fun end() {
            process.outputStream.close()
            check(process.waitFor(5, TimeUnit.SECONDS)) { "Python does not end" }
        }
    }

    /** What the test writes comes out of the port; what the mapper writes to the port ends up in [written]. */
    private inner class Receiver {
        private val python =
            Python(
                """
                import os, pty, select, sys, tty
                own, port = pty.openpty()
                tty.setraw(port)
                os.symlink(os.ttyname(port), sys.argv[1])
                print("ready")
                while True:
                    for ready in select.select([0, own], [], [])[0]:
                        data = os.read(ready, 1024)
                        if ready == own:
                            print("written", data)
                        elif data:
                            os.write(own, data)
                        else:
                            os.unlink(sys.argv[1])
                            sys.exit()
                """,
            )

        fun send(vararg lines: String) {
            python.process.outputStream.run {
                write(lines.joinToString("") { "$it\r\n" }.toByteArray())
                flush()
            }
        }

        /** Pulled out. Returns what the mapper has written to it. */
        fun end(): String {
            python.end()
            return python.process.inputReader().readText()
        }
    }

    private fun source() = NmeaSerialSource(SystemClock, builtAt, Dispatchers.IO) { openPort(ReceiverPort(name.path)) }

    private suspend fun PositionSource.awaitStatus(expected: SourceStatus) =
        withTimeout(12.seconds) {
            status.first {
                it ==
                    expected
            }
        }

    private suspend fun PositionSource.awaitProblem(problem: SourceProblem) =
        awaitStatus(SourceStatus.Unavailable(problem))

    @BeforeTest
    fun onlyWherePortsCanBeMade() = assumeTrue("Windows has no pseudo-terminals", File("/dev/ptmx").exists())

    @AfterTest
    fun cleanUp() {
        running.forEach { it.destroyForcibly() }
        folder.deleteRecursively()
    }

    @Test
    fun aReceiverThatIsPulledOutAndComesBack() =
        runBlocking {
            val source = source()
            source.start()
            source.awaitProblem(SourceProblem.NOT_CONNECTED)
            repeat(2) {
                val receiver = Receiver()
                source.awaitStatus(SourceStatus.Running)
                source.awaitFix(receiver)
                assertEquals("", receiver.end())
                source.awaitProblem(SourceProblem.NOT_CONNECTED)
            }
            source.stop()
        }

    /** Sends until the first fix comes: only who listens in time gets it. */
    private suspend fun PositionSource.awaitFix(receiver: Receiver) =
        withTimeout(5.seconds) {
            val sending =
                launch {
                    while (true) {
                        receiver.send(GGA, GSA, RMC)
                        delay(100.milliseconds)
                    }
                }
            assertEquals(time("2026-12-23T14:32:04Z"), fixes.first().time)
            sending.cancel()
        }

    @Test
    fun aPortThatAnotherProgramHas() =
        runBlocking {
            val receiver = Receiver()
            val other =
                Python(
                    """
                    import fcntl, os, sys
                    port = os.open(sys.argv[1], os.O_RDWR | os.O_NOCTTY)
                    fcntl.flock(port, fcntl.LOCK_EX | fcntl.LOCK_NB)
                    print("ready")
                    sys.stdin.read()
                    """,
                )
            val source = source()
            source.start()
            source.awaitProblem(SourceProblem.IN_USE)
            other.end()
            source.awaitStatus(SourceStatus.Running)
            // Now the mapper has the lock, so another program that asks for it does not get it
            val refused =
                Python(
                    """
                    import fcntl, os, sys
                    port = os.open(sys.argv[1], os.O_RDWR | os.O_NOCTTY)
                    print("ready")
                    try:
                        fcntl.flock(port, fcntl.LOCK_EX | fcntl.LOCK_NB)
                    except BlockingIOError:
                        print("refused")
                    """,
                )
            assertEquals("refused", refused.process.inputReader().readLine())
            source.stop()
            assertEquals("", receiver.end())
        }

    @Test
    fun aPortThatMayNotBeRead() =
        runBlocking {
            val receiver = Receiver()
            val port = name.canonicalFile
            check(port.setReadable(false, false) && port.setWritable(false, false))
            val source = source()
            source.start()
            source.awaitProblem(SourceProblem.NO_PERMISSION)
            source.stop()
            assertEquals("", receiver.end())
        }

    @Test
    fun somethingThatIsNoPort() =
        runBlocking {
            File(name.path).writeText("text")
            val source = source()
            source.start()
            source.awaitProblem(SourceProblem.NOT_CONNECTED)
            source.stop()
        }
}
