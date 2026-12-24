// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import nl.pe1mew.thingsmapper.data.db.ThingsMapperDb
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** The way from one version of the database to the next (REQ-NF-013); the released ones come with TC-ST-02. */
class VersionTest {
    private val folder = Files.createTempDirectory("things-mapper")
    private val file = folder.resolve("test.db")

    /** The next version, which has one table more. */
    private class Next(
        private val fails: Boolean = false,
    ) : SqlSchema<QueryResult.Value<Unit>> by ThingsMapperDb.Schema {
        override val version = ThingsMapperDb.Schema.version + 1

        override fun migrate(
            driver: SqlDriver,
            oldVersion: Long,
            newVersion: Long,
            vararg callbacks: AfterVersion,
        ): QueryResult.Value<Unit> {
            driver.execute(null, "CREATE TABLE more (id TEXT)", 0)
            check(!fails) { "half way" }
            return QueryResult.Unit
        }
    }

    @AfterTest
    fun clean() {
        folder.toFile().deleteRecursively()
    }

    private fun open(schema: SqlSchema<QueryResult.Value<Unit>> = ThingsMapperDb.Schema) =
        sqliteFile(file, schema).run {
            val result = version() to pragma("table_info(more)")
            close()
            result
        }

    @Test
    fun onlyTheUserCanReadTheDatabase() {
        val driver = sqliteFile(file)
        val rights = Files.list(folder).use { all -> all.toList().associate { "${it.fileName}" to rightsOf(it) } }
        driver.close()
        assertEquals(listOf("test.db", "test.db-shm", "test.db-wal").associateWith { "rw-------" }, rights)
    }

    private fun rightsOf(file: Path) = PosixFilePermissions.toString(Files.getPosixFilePermissions(file))

    @Test
    fun aDatabaseIsBroughtUpToDateOnce() {
        assertEquals(1L to null, open())
        assertEquals(1L to null, open())
        assertEquals(2L to "0", open(Next()))
        assertEquals(2L to "0", open(Next()))
    }

    @Test
    fun aStepThatFailsLeavesTheOldVersion() {
        open()
        assertFailsWith<IllegalStateException> { open(Next(fails = true)) }
        assertNull(open().second)
        assertEquals(2, open(Next()).first)
    }

    @Test
    fun aNewerDatabaseIsRefusedAndNotTouched() {
        open(Next())
        assertFailsWith<IllegalStateException> { open() }
        assertEquals(2, open(Next()).first)
    }
}
