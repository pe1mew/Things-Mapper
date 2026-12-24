// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import android.content.Context
import android.database.sqlite.SQLiteDatabaseLockedException
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.data.db.ThingsMapperDb

private const val INCREMENTAL = 2L

/** Opens the database [name] of the app, and makes it or brings it up to date first. */
public suspend fun openDatabase(
    context: Context,
    clock: Clock,
    name: String = "thingsmapper.db",
): LocalDatabase = LocalDatabase(DbAccess.open { androidDriver(context, name) }, clock)

internal fun androidDriver(
    context: Context,
    name: String,
): AndroidSqliteDriver {
    val configuration =
        SupportSQLiteOpenHelper.Configuration
            .builder(context)
            .name(name)
            .callback(DbCallback())
            .build()
    val helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
    helper.setWriteAheadLoggingEnabled(true)
    // Opened here, so that a failure shows now and not at the first query
    helper.writableDatabase
    return AndroidSqliteDriver(helper)
}

/** Android gives every connection of its pool the same settings, except what a PRAGMA sets: that is for the writer. */
private class DbCallback : AndroidSqliteDriver.Callback(ThingsMapperDb.Schema) {
    override fun onConfigure(db: SupportSQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
        db.pragma("busy_timeout = $BUSY_TIMEOUT_MS")
        db.pragma("synchronous = NORMAL")
        // Android has made a table of its own already, and after the first one only VACUUM changes this
        if (db.pragma("auto_vacuum") != INCREMENTAL) {
            db.pragma("auto_vacuum = $INCREMENTAL")
            db.execSQL("VACUUM")
        }
    }

    private fun SupportSQLiteDatabase.pragma(text: String): Long? =
        query("PRAGMA $text").use { if (it.moveToFirst()) it.getLong(0) else null }
}

internal actual fun Throwable.isBusy(): Boolean = this is SQLiteDatabaseLockedException

internal actual fun SqlDriver.returnSpace() = returnSpaceByReading()
