// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.MeasurementId
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.SessionEnd
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.SessionRecovery
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.testing.Storage
import nl.pe1mew.thingsmapper.testing.TestClock
import nl.pe1mew.thingsmapper.testing.exampleSession
import nl.pe1mew.thingsmapper.testing.exampleTime
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val DATABASES = 4
private const val KILLS = 25

/** The process is killed at 100 random moments (TC-UP-04, TC-UP-25, TC-SO-06). */
class CrashTest {
    @Test
    fun nothingIsLostWhenTheProcessIsKilled() =
        runBlocking {
            List(
                DATABASES,
            ) { async(Dispatchers.IO) { onFolder { killAndCheck(it, Random(it.hashCode())) } } }.awaitAll()
            Unit
        }

    private suspend fun killAndCheck(
        folder: Path,
        random: Random,
    ) {
        onDatabase(folder) { sessions.start(exampleSession()) }
        folder.settings().set(COUNTER, 0)
        repeat(KILLS) { run ->
            killedAfter(random.nextLong(60), folder, "$run")
            onDatabase(folder) { check(folder) }
        }
    }

    /** What the next start finds. */
    private suspend fun Storage.check(folder: Path) {
        val session = SessionId("session-1")
        val stored = measurements.measurements(session).toList()
        val ids = stored.map { it.id }.toSet()
        val noted = folder.ids("stored")
        assertTrue(ids.containsAll(noted), "a stored measurement is gone")
        // The last one may be stored and not noted yet
        assertTrue(ids.size <= noted.size + KILLS)
        assertTrue(stored.all { it.receptions.size == 2 }, "a part of a measurement is stored")
        outbox.recover(setOf(TargetId.CUSTOM))
        val uploads = checkNotNull(sessions.summary(session).first()).uploads[TargetId.CUSTOM].orEmpty()
        assertEquals(stored.size.toLong(), uploads.values.sum(), "a measurement without its upload item")
        assertEquals(
            setOf(OutboxState.PENDING, OutboxState.DONE),
            uploads.keys + OutboxState.DONE + OutboxState.PENDING,
        )
        val sent = folder.ids("sent")
        assertTrue(sent.toSet().size >= uploads.getOrDefault(OutboxState.DONE, 0))
        assertTrue(sent.size - sent.toSet().size <= BATCH * KILLS, "more than a batch sent twice for a crash")
        assertTrue(folder.settings().observe(COUNTER).value >= 0, "the settings are gone")
    }

    /** The whole start-up step, once the last process is gone. */
    @Test
    fun theNextStartFinishesTheSession() =
        runBlocking {
            onFolder { folder ->
                onDatabase(folder) { sessions.start(exampleSession()) }
                killedAfter(100, folder, "0")
                onDatabase(folder) {
                    val recovery =
                        SessionRecovery(sessions, measurements, fixes, outbox, { _, _ -> emptyList() })
                            .run(setOf(TargetId.CUSTOM))
                    val session = recovery.sessions.single()
                    val last = measurements.measurements(session.session).toList().last()
                    val ended = sessions.sessions().first().single()
                    assertEquals(SessionEnd.INTERRUPTED, ended.endedBy)
                    assertEquals(ended.endedAt, session.endedAt)
                    assertTrue(session.endedAt >= last.receivedAt)
                    assertEquals(session.waiting.toInt(), outbox.nextBatch(TargetId.CUSTOM, Int.MAX_VALUE).size)
                    assertEquals(emptyList(), sessions.unfinished())
                }
            }
        }

    private fun Path.settings() = FileSettings(resolve("settings.properties").toString())

    private fun Path.ids(name: String): List<MeasurementId> =
        resolve(name).let { if (Files.exists(it)) Files.readAllLines(it) else emptyList() }.map(::MeasurementId)

    private suspend fun onDatabase(
        folder: Path,
        test: suspend Storage.() -> Unit,
    ) {
        val database = openDatabase(folder.resolve("test.db"), TestClock(exampleTime(86_400)))
        try {
            database.storage().test()
        } finally {
            database.close()
        }
    }

    private suspend fun onFolder(test: suspend (Path) -> Unit) {
        val folder = Files.createTempDirectory("things-mapper-crash")
        try {
            test(folder)
        } finally {
            folder.toFile().deleteRecursively()
        }
    }

    /** Runs [main] in a process of its own and kills it [ms] after it has stored its first uplink. */
    private fun killedAfter(
        ms: Long,
        folder: Path,
        run: String,
    ) {
        val java = Path.of(System.getProperty("java.home"), "bin", "java").toString()
        val classes = System.getProperty("java.class.path")
        val process =
            ProcessBuilder(
                java,
                "-Xmx128m",
                "-cp",
                classes,
                "nl.pe1mew.thingsmapper.data.KilledProcessKt",
                "$folder",
                run,
            ).redirectError(ProcessBuilder.Redirect.INHERIT)
                .start()
        val word = process.inputReader().readLine()
        Thread.sleep(ms)
        val worked = process.isAlive
        process.destroyForcibly().waitFor(10, TimeUnit.SECONDS)
        assertEquals("ready" to true, word to worked, "the process ended by itself")
    }
}
