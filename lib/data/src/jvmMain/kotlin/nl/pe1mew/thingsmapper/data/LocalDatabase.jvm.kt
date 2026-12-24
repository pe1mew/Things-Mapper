// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import app.cash.sqldelight.TransacterImpl
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlSchema
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.data.db.ThingsMapperDb
import okio.Path.Companion.toOkioPath
import org.sqlite.SQLiteErrorCode
import org.sqlite.SQLiteException
import java.nio.file.Files
import java.nio.file.Path

/** Opens the database in [file], and makes it or brings it up to date first. */
public suspend fun openDatabase(
    file: Path,
    clock: Clock,
): LocalDatabase = LocalDatabase(DbAccess.open { sqliteFile(file) }, clock)

internal fun sqliteFile(
    file: Path,
    schema: SqlSchema<QueryResult.Value<Unit>> = ThingsMapperDb.Schema,
): SqliteFile {
    file.toAbsolutePath().parent?.let(Files::createDirectories)
    // It holds where the user has been. SQLite gives its other files the rights of this one
    if (Files.notExists(file)) keepPrivate(Files.createFile(file).toOkioPath())
    val driver = SqliteFile(file.toString())
    object : TransacterImpl(driver) {}.transaction {
        val version = driver.version()
        check(version <= schema.version) { "$file comes from a newer version of Things Mapper" }
        when (version) {
            schema.version -> return@transaction
            0L -> schema.create(driver)
            else -> schema.migrate(driver, version, schema.version)
        }
        driver.execute(null, "PRAGMA user_version = ${schema.version}", 0)
    }
    return driver
}

internal actual fun Throwable.isBusy(): Boolean =
    this is SQLiteException && resultCode.code and PRIMARY_CODE == SQLiteErrorCode.SQLITE_BUSY.code

/** The rest of a result code only tells more of the cause. */
private const val PRIMARY_CODE = 0xFF
