// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.testing.TestClock
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal fun SqlDriver.pragma(name: String): String? =
    executeQuery(null, "PRAGMA $name", { QueryResult.Value(if (it.next().value) it.getString(0) else null) }, 0).value

/** How the file is opened (TDS-5.1, TC-ST-12); each platform has a driver of its own. */
abstract class DatabaseFileContract {
    protected abstract suspend fun withDatabase(
        clock: Clock,
        test: suspend (LocalDatabase) -> Unit,
    )

    private fun test(block: suspend LocalDatabase.() -> Unit): TestResult =
        runTest {
            withDatabase(TestClock()) { it.block() }
        }

    @Test
    fun theWriterKeepsTheRules() =
        test {
            val names = listOf("foreign_keys", "synchronous", "busy_timeout", "auto_vacuum", "journal_mode")
            val values = access.write { names.map { access.driver.pragma(it) } }
            assertEquals(listOf("1", "1", "5000", "2", "wal"), values)
        }

    @Test
    fun everyReaderHasTheSameFile() =
        test {
            sessions.start(exampleSession())
            val modes = List(8) { withContext(access.reader) { access.driver.pragma("journal_mode") } }
            assertEquals(setOf<String?>("wal"), modes.toSet())
        }

    @Test
    fun aDeletionGivesTheSpaceBack() =
        test {
            sessions.start(exampleSession())
            repeat(500) { store(exampleMeasurement("m-$it")) }
            val full = pages()
            sessions.delete(setOf(SessionId("session-1")))
            assertEquals("0", access.write { access.driver.pragma("freelist_count") })
            assertTrue(pages() < full / 2, "$full pages became ${pages()}")
        }

    /** Reads and writes at the same time, from many sides. */
    @Test
    fun manyMayUseItAtOnce() =
        test {
            sessions.start(exampleSession())
            withContext(kotlinx.coroutines.Dispatchers.Default) {
                val writers = List(4) { w -> async { repeat(50) { store(exampleMeasurement("m-$w-$it")) } } }
                val readers = List(4) { async { repeat(50) { measurements.provisional(SessionId("session-1")) } } }
                (writers + readers).awaitAll()
            }
            assertEquals(200, access.read { measurementQueries.counts("session-1").executeAsOne().total })
        }

    private suspend fun LocalDatabase.pages(): Int = access.write { access.driver.pragma("page_count") }!!.toInt()

    private suspend fun LocalDatabase.store(measurement: nl.pe1mew.thingsmapper.core.Measurement) =
        storage().store(measurement)
}
