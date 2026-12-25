// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.InstallationIdNotice
import nl.pe1mew.thingsmapper.core.InstallationIdStore
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.SettingsStore
import nl.pe1mew.thingsmapper.testing.InstallationIdStoreContract
import nl.pe1mew.thingsmapper.testing.SettingsStoreContract
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
private fun newFolder(): Path = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "things-mapper-${Uuid.random()}"

class FileSettingsTest : SettingsStoreContract() {
    private val folder = newFolder()
    private val path = folder / "new" / "settings.properties"

    override fun open(): SettingsStore = FileSettings(path.toString())

    @AfterTest
    fun clean() = FileSystem.SYSTEM.deleteRecursively(folder)

    @Test
    fun theFileIsEasyToRead() =
        runTest {
            open().set(SettingKey.text("b", DetailLevel.BASIC, ""), "two\nlines")
            open().set(SettingKey.flag("a", DetailLevel.BASIC, false), true)
            assertEquals("a=true\nb=two\\nlines\n", FileSystem.SYSTEM.read(path) { readUtf8() })
            assertEquals(listOf(path), FileSystem.SYSTEM.list(path.parent!!))
        }
}

class FileSettingsWriteTest {
    private val folder = newFolder()
    private val path = folder / "settings.properties"

    @AfterTest
    fun clean() = FileSystem.SYSTEM.deleteRecursively(folder)

    /** TC-SO-06: at every moment the file on the disk is a whole one, the old or the new. */
    @Test
    fun theFileIsWholeAtEveryMoment() =
        runTest {
            val settings = FileSettings(path.toString())
            val text = SettingKey.text("text", DetailLevel.BASIC, "")
            val sizes = setOf(20_000, 40_000)
            settings.set(text, "x".repeat(sizes.first()))
            val seen = mutableSetOf<Int>()
            withContext(Dispatchers.Default) {
                val writer = launch { repeat(100) { settings.set(text, "x".repeat(sizes.elementAt(it % 2))) } }
                while (writer.isActive) seen += FileSystem.SYSTEM.read(path) { readUtf8() }.length
            }
            assertEquals(sizes.map { "text=\n".length + it }.toSet(), seen)
        }
}

class FileInstallationIdTest : InstallationIdStoreContract() {
    private val folder = newFolder()
    private val path = (folder / "installation.json").toString()
    private val notices = mutableListOf<InstallationIdNotice>()

    override fun open(): InstallationIdStore = open("machine-1")

    private fun open(machine: String) = FileInstallationId(path, { machine }, notices::add)

    @AfterTest
    fun clean() = FileSystem.SYSTEM.deleteRecursively(folder)

    /** TC-UP-14. */
    @Test
    fun aCopyOnAnotherMachineGetsAnIdOfItsOwn() =
        runTest {
            val old = open("machine-1\n").get()
            val new = open("machine-2\n").get()
            assertNotEquals(old, new)
            assertEquals(listOf<InstallationIdNotice>(InstallationIdNotice.Renewed(old, new)), notices)
            assertEquals(new, open("machine-2").get())
            assertEquals(1, notices.size)
        }

    /** TC-UP-14. */
    @Test
    fun aMachineWithoutAnIdKeepsTheId() =
        runTest {
            val id = open("machine-1").get()
            val store = open("\n")
            assertEquals(listOf(id, id), listOf(store.get(), store.get()))
            assertEquals(listOf<InstallationIdNotice>(InstallationIdNotice.MachineUnknown), notices)
            assertEquals(id, open("machine-1").get())
        }

    @Test
    fun anIdMadeWithoutAMachineBelongsToTheFirstOne() =
        runTest {
            val id = open("").get()
            assertEquals(id, open("machine-1").get())
            assertNotEquals(id, open("machine-2").get())
        }

    @Test
    fun aFileThatCannotBeReadGivesANewId() =
        runTest {
            for (text in listOf("", "{}", "[1]", """{"id":""}""", """{"id":{}}""")) {
                FileSystem.SYSTEM.createDirectories(folder)
                FileSystem.SYSTEM.write(path.toPath()) { writeUtf8(text) }
                notices.clear()
                val id = open().get()
                assertEquals(listOf<InstallationIdNotice>(InstallationIdNotice.Renewed(null, id)), notices, text)
                assertEquals(id, open().get())
            }
        }

    @Test
    fun theFileDoesNotGiveTheMachineAway() =
        runTest {
            open("a-very-secret-machine").get()
            assertFalse("secret" in FileSystem.SYSTEM.read(path.toPath()) { readUtf8() })
        }
}
