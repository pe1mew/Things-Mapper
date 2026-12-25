// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import app.cash.sqldelight.Query
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CloseableCoroutineDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.newFixedThreadPoolContext
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.data.db.ThingsMapperDb
import kotlin.concurrent.Volatile

/** How long another program may hold the file before a write fails; it is then tried once more. */
internal const val BUSY_TIMEOUT_MS = 5000

private const val READERS = 2

/**
 * The one way to the database (TDS-2.3): every write runs on one thread, so writes never meet each
 * other, and reads run beside them on threads of their own.
 */
@OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
internal class DbAccess private constructor(
    private val writer: CloseableCoroutineDispatcher,
    val driver: SqlDriver,
) {
    private val db = ThingsMapperDb(driver)

    private val readers = newFixedThreadPoolContext(READERS, "db-read")
    val reader: CoroutineDispatcher get() = readers

    @Volatile
    private var isClosed = false

    /** Runs [block] in a transaction, to its end also when the caller is cancelled meanwhile. */
    suspend fun <T> write(block: ThingsMapperDb.() -> T): T {
        currentCoroutineContext().ensureActive()
        return withContext(writer + NonCancellable) {
            @Suppress("TooGenericExceptionCaught") // Every platform has an exception of its own for this
            try {
                db.transactionWithResult { db.block() }
            } catch (e: Exception) {
                if (!e.isBusy()) throw e
                db.transactionWithResult { db.block() }
            }
        }
    }

    /** Ends its caller like a cancellation once the database is closed: a screen may still ask while the app ends. */
    suspend fun <T> read(block: ThingsMapperDb.() -> T): T =
        withContext(reader) {
            @Suppress("TooGenericExceptionCaught") // Every platform has an exception of its own for this
            try {
                db.block()
            } catch (e: Exception) {
                throw if (isClosed) CancellationException("The database is closed", e) else e
            }
        }

    /** Reads now, and again after changes of the [tables]; a slow reader skips what lies between. */
    fun <T> watch(
        vararg tables: String,
        block: ThingsMapperDb.() -> T,
    ): Flow<T> =
        flow {
            val changes = Channel<Unit>(Channel.CONFLATED)
            changes.trySend(Unit)
            val listener = Query.Listener { changes.trySend(Unit) }
            driver.addListener(*tables, listener = listener)
            try {
                changes.consumeEach { emit(read(block)) }
            } finally {
                driver.removeListener(*tables, listener = listener)
            }
        }

    suspend fun close() {
        isClosed = true
        withContext(writer + NonCancellable) { driver.close() }
        readers.close()
        writer.close()
    }

    companion object {
        /** [create] opens the database, on the thread that writes. */
        suspend fun open(create: () -> SqlDriver): DbAccess {
            val writer = newSingleThreadContext("db-write")
            return DbAccess(writer, withContext(writer) { create() })
        }
    }
}

/** Whether another program holds the database (`SQLITE_BUSY`). */
internal expect fun Throwable.isBusy(): Boolean

/** Gives the pages that a deletion left empty back to the disk; inside a transaction. */
internal expect fun SqlDriver.returnSpace()

/** SQLite does one page for every step of the statement, so it has to be read to its end. */
internal fun SqlDriver.returnSpaceByReading() {
    val count = { cursor: SqlCursor ->
        QueryResult.Value(generateSequence { cursor.next().value.takeIf { it } }.count())
    }
    executeQuery(null, "PRAGMA incremental_vacuum", count, 0)
}
