// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import app.cash.sqldelight.Query
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.JdbcDriver
import java.sql.Connection
import java.sql.DriverManager
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArraySet

/**
 * The database file on the desktop. Every thread of [DbAccess] keeps its connection open: the driver
 * of SQLDelight opens one for each query, and with the last one SQLite closes its journal too.
 */
internal class SqliteFile(
    private val path: String,
) : JdbcDriver() {
    private val listeners = ConcurrentHashMap<String, MutableSet<Query.Listener>>()
    private val opened = ConcurrentLinkedQueue<Connection>()
    private val ofThread = ThreadLocal.withInitial { open().also(opened::add) }

    override fun getConnection(): Connection = ofThread.get()

    override fun closeConnection(connection: Connection) = Unit

    /** Not a word of a transaction is written before it has the file for itself. */
    override fun Connection.beginTransaction() = run("BEGIN IMMEDIATE")

    override fun Connection.endTransaction() = run("COMMIT")

    override fun Connection.rollbackTransaction() = run("ROLLBACK")

    override fun close() {
        opened.forEach(Connection::close)
    }

    override fun addListener(
        vararg queryKeys: String,
        listener: Query.Listener,
    ) {
        queryKeys.forEach { listeners.getOrPut(it, ::CopyOnWriteArraySet).add(listener) }
    }

    override fun removeListener(
        vararg queryKeys: String,
        listener: Query.Listener,
    ) {
        queryKeys.forEach { listeners[it]?.remove(listener) }
    }

    override fun notifyListeners(vararg queryKeys: String) {
        queryKeys.flatMapTo(mutableSetOf()) { listeners[it].orEmpty() }.forEach(Query.Listener::queryResultsChanged)
    }

    /** These hold for one connection only, except the second: that one counts before the first table. */
    private fun open(): Connection =
        DriverManager.getConnection("jdbc:sqlite:$path").apply {
            run("PRAGMA busy_timeout = $BUSY_TIMEOUT_MS")
            run("PRAGMA auto_vacuum = INCREMENTAL")
            run("PRAGMA journal_mode = WAL")
            run("PRAGMA synchronous = NORMAL")
            run("PRAGMA foreign_keys = ON")
        }
}

private fun Connection.run(sql: String) {
    createStatement().use { it.execute(sql) }
}

internal fun SqliteFile.version(): Long =
    executeQuery(null, "PRAGMA user_version", { QueryResult.Value(if (it.next().value) it.getLong(0) else null) }, 0)
        .value ?: 0

/** `executeUpdate` runs a statement to its end; the other ways stop after the first page. */
internal actual fun SqlDriver.returnSpace() {
    (this as SqliteFile).getConnection().createStatement().use { it.executeUpdate("PRAGMA incremental_vacuum") }
}
