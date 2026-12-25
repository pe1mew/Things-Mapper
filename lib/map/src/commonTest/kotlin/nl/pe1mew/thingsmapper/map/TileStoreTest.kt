// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.TileValidators
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** TC-MA-03: the tiles on the disk. */
class TileStoreTest {
    private val files = FakeFileSystem()
    private val folder = "/cache/tiles".toPath()
    private val source = TileSource("https://example.org/{z}/{x}/{y}", Attribution("a test"))

    private fun store(maxBytes: Long = 1_000_000) = TileStore(folder, maxBytes, files)

    private fun tile(size: Int = 1000) =
        StoredTile(ByteArray(size) { it.toByte() }, TileValidators("e", null), EpochNanos(5))

    private fun id(x: Int) = TileId(9, x, 7)

    @Test
    fun aTileComesBackAsItWas() =
        runTest {
            store().write(source, id(1), tile())
            val read = assertNotNull(store().read(source, id(1)))
            assertContentEquals(tile().bytes, read.bytes)
            assertEquals(TileValidators("e", null), read.validators)
            assertEquals(EpochNanos(5), read.freshUntil)
            assertNull(store().read(source, id(2)))
            assertNull(
                store().read(TileSource("https://example.com/{z}/{x}/{y}", Attribution("a test")), id(1)),
                "of another server",
            )
        }

    /** The power of a Raspberry Pi may fail at any moment. */
    @Test
    fun aDamagedFileCountsAsAbsent() =
        runTest {
            store().write(source, id(1), tile())
            val file = files.allPaths.single { files.metadata(it).isRegularFile }
            val whole = files.read(file) { readByteArray() }
            for (size in listOf(0, 3, 10, 14, 20, 500, whole.size - 1)) {
                files.write(file) { write(whole, 0, size) }
                assertNull(store().read(source, id(1)), "$size bytes")
            }
            files.write(file) { write(ByteArray(2000) { -1 }) }
            assertNull(store().read(source, id(1)))
        }

    @Test
    fun aFullStoreLosesTheTilesThatWereNotUsed() =
        runTest {
            val before = store(maxBytes = 11_000)
            repeat(10) { before.write(source, id(it), tile()) }
            // After a restart: only number 0 is used, then new ones come
            val store = store(maxBytes = 11_000)
            assertNotNull(store.read(source, id(0)))
            repeat(3) { store.write(source, id(100 + it), tile()) }
            assertTrue(store.bytes() <= 11_000, "${store.bytes()}")
            assertNotNull(store.read(source, id(0)))
            repeat(3) { assertNotNull(store.read(source, id(100 + it))) }
            val left = (1..9).filter { store.read(source, id(it)) != null }
            assertTrue(left.size in 4..7, "$left")
        }

    /** The user gives the tiles less room, or more. */
    @Test
    fun theRoomCanChange() =
        runTest {
            val store = store(maxBytes = 11_000)
            repeat(10) { store.write(source, id(it), tile()) }
            store.maxBytes = 5_000
            store.trim()
            assertTrue(store.bytes() in 3_000..5_000, "${store.bytes()}")
            val less = store.bytes()
            store.maxBytes = 11_000
            store.trim()
            assertEquals(less, store.bytes())
            repeat(5) { store.write(source, id(100 + it), tile()) }
            assertTrue(store.bytes() > less + 5_000, "${store.bytes()}")
        }

    @Test
    fun aTileThatIsWrittenAgainCountsOnce() =
        runTest {
            val store = store()
            store.write(source, id(1), tile())
            val bytes = store.bytes()
            repeat(5) { store.write(source, id(1), tile()) }
            assertEquals(bytes, store.bytes())
            assertEquals(bytes, store().bytes())
        }

    @Test
    fun afterClearingNothingIsLeft() =
        runTest {
            val store = store()
            store.write(source, id(1), tile())
            store.clear()
            assertNull(store.read(source, id(1)))
            assertEquals(0, store.bytes())
            assertTrue(!files.exists(folder))
            store.clear()
        }
}
