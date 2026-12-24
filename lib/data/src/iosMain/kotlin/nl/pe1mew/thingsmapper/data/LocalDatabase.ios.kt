// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import co.touchlab.sqliter.DatabaseConfiguration
import co.touchlab.sqliter.SynchronousFlag
import co.touchlab.sqliter.interop.SQLiteException
import co.touchlab.sqliter.longForQuery
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.data.db.ThingsMapperDb

private const val INCREMENTAL = 2L
private const val READ_CONNECTIONS = 2

/** Opens the database [name] in [folder], and makes it or brings it up to date first. */
public suspend fun openDatabase(
    folder: String,
    clock: Clock,
    name: String = "thingsmapper.db",
): LocalDatabase = LocalDatabase(DbAccess.open { nativeDriver(folder, name) }, clock)

internal fun nativeDriver(
    folder: String,
    name: String,
): NativeSqliteDriver =
    NativeSqliteDriver(ThingsMapperDb.Schema, name, READ_CONNECTIONS, onConfiguration = { configuration ->
        configuration.copy(
            extendedConfig =
                DatabaseConfiguration.Extended(
                    foreignKeyConstraints = true,
                    busyTimeout = BUSY_TIMEOUT_MS,
                    basePath = folder,
                    synchronousFlag = SynchronousFlag.NORMAL,
                ),
            lifecycleConfig =
                DatabaseConfiguration.Lifecycle(
                    onCreateConnection = { connection ->
                        if (connection.longForQuery("PRAGMA auto_vacuum") != INCREMENTAL) {
                            connection.rawExecSql("PRAGMA auto_vacuum = $INCREMENTAL")
                            connection.rawExecSql("VACUUM")
                        }
                    },
                ),
        )
    })

internal actual fun Throwable.isBusy(): Boolean =
    this is SQLiteException && message?.contains("database is locked") == true

internal actual fun SqlDriver.returnSpace() = returnSpaceByReading()
