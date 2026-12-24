// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.StoredUplink
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.testing.TestClock
import nl.pe1mew.thingsmapper.testing.exampleFix
import nl.pe1mew.thingsmapper.testing.exampleItem
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.exampleSession
import nl.pe1mew.thingsmapper.testing.exampleTime
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

/**
 * TC-ST-12. The test plan asks for 10 messages in a second for 5 minutes: `-Pload=10x300`.
 * Every build runs a shorter and denser one. A third number is the pause between two exports in ms.
 */
class LoadTest {
    private val folder: Path = Files.createTempDirectory("things-mapper")
    private val file = folder.resolve("test.db")
    private val session = SessionId("session-1")

    @AfterTest
    fun clean() {
        folder.toFile().deleteRecursively()
    }

    @Test
    fun aFullLoadLosesNothing() =
        runBlocking(Dispatchers.Default) {
            val rate = Integer.getInteger("load.rate", 200)
            val total = rate * Integer.getInteger("load.seconds", 4)
            val database = openDatabase(file, TestClock(exampleTime(1_000_000)))
            val storage = database.storage()
            storage.sessions.start(exampleSession())
            var exports = 0
            val export =
                launch {
                    while (true) {
                        storage.measurements.measurements(session).collect()
                        exports++
                        delay(Integer.getInteger("load.pause", 0).milliseconds)
                    }
                }
            val sent =
                TargetId.entries.map { target ->
                    async {
                        var done = 0
                        while (done < total) {
                            val batch = storage.outbox.nextBatch(target, 2)
                            batch.forEach { storage.outbox.save(it.copy(state = OutboxState.DONE)) }
                            done += batch.size
                            if (batch.isEmpty()) delay(20.milliseconds)
                        }
                        done
                    }
                }
            val times = mutableListOf<Duration>()
            repeat(total) { i ->
                times +=
                    measureTime {
                        storage.fixes.append(session, exampleFix(i / rate))
                        val items = TargetId.entries.map { exampleItem("$i", it) }
                        storage.measurements.storeUplink(StoredUplink(exampleMeasurement("$i"), emptyList(), items))
                    }
                delay(1.seconds / rate - times.last())
            }
            assertEquals(listOf(total, total), sent.awaitAll())
            export.cancelAndJoin()
            val summary = checkNotNull(storage.sessions.summary(session).first())
            assertEquals(total.toLong(), summary.measurements)
            assertEquals(TargetId.entries.associateWith { mapOf(OutboxState.DONE to total.toLong()) }, summary.uploads)
            database.close()
            times.sort()
            val (half, most) = listOf(times[total / 2], times[total * 99 / 100])
            println("LOAD $total uplinks: half within $half, 99 % $most, all ${times.last()}, $exports exports")
        }

    /** Longer than one write waits: the second try succeeds. */
    @Test
    fun anotherProgramMayHoldTheFileForAWhile() =
        runBlocking(Dispatchers.Default) {
            val database = openDatabase(file, TestClock())
            val storage = database.storage()
            storage.sessions.start(exampleSession())
            DriverManager.getConnection("jdbc:sqlite:$file").use { other ->
                other.createStatement().execute("BEGIN IMMEDIATE")
                val write = async { measureTime { storage.store(exampleMeasurement()) } }
                delay(6.seconds)
                other.createStatement().execute("COMMIT")
                assertTrue(write.await() > 5.seconds)
            }
            assertEquals(
                1,
                storage.sessions
                    .summary(session)
                    .first()
                    ?.measurements,
            )
            database.close()
        }
}
