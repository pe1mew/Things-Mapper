// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.data.db.ThingsMapperDb
import nl.pe1mew.thingsmapper.testing.EventStoreContract
import nl.pe1mew.thingsmapper.testing.MeasurementStoreContract
import nl.pe1mew.thingsmapper.testing.OutboxStoreContract
import nl.pe1mew.thingsmapper.testing.ProfileStoreContract
import nl.pe1mew.thingsmapper.testing.SessionRecoveryContract
import nl.pe1mew.thingsmapper.testing.SessionStoreContract
import nl.pe1mew.thingsmapper.testing.Storage
import java.nio.file.Files
import java.util.Properties
import java.util.concurrent.CountDownLatch
import kotlin.test.Test
import kotlin.test.assertFailsWith

class DatabaseFileTest : DatabaseFileContract() {
    override suspend fun withDatabase(
        clock: Clock,
        test: suspend (LocalDatabase) -> Unit,
    ) = onTestDatabase(clock, test)
}

class SessionStoreTest : SessionStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

class MeasurementStoreTest : MeasurementStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

class OutboxStoreTest : OutboxStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

class SessionRecoveryTest : SessionRecoveryContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

class ProfileStoreTest : ProfileStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

class EventStoreTest : EventStoreContract() {
    override suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    ) = onTestDatabase(clock) { test(it.storage()) }
}

class ClosedDatabaseTest {
    /** The window of the desktop still shows, and still reads, while its files are closed. */
    @Test
    fun aReadThatComesTooLateIsCancelled() =
        runBlocking<Unit> {
            val db = DbAccess.open { JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, Properties(), ThingsMapperDb.Schema) }
            val hasBegun = CompletableDeferred<Unit>()
            val isClosed = CountDownLatch(1)
            val read =
                CoroutineScope(Dispatchers.Default).async {
                    db.read {
                        hasBegun.complete(Unit)
                        isClosed.await()
                        sessionQueries.byId("s-1").executeAsOneOrNull()
                    }
                }
            hasBegun.await()
            db.close()
            isClosed.countDown()
            assertFailsWith<CancellationException> { read.await() }
        }
}

private suspend fun onTestDatabase(
    clock: Clock,
    test: suspend (LocalDatabase) -> Unit,
) {
    val folder = Files.createTempDirectory("things-mapper")
    val database = openDatabase(folder.resolve("new/test.db"), clock)
    try {
        test(database)
    } finally {
        database.close()
        folder.toFile().deleteRecursively()
    }
}
