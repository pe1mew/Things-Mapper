// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.ReportFile
import nl.pe1mew.thingsmapper.ui.SaveResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.zip.ZipFile
import kotlin.io.path.createDirectory
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.div
import kotlin.io.path.getPosixFilePermissions
import kotlin.io.path.readText
import kotlin.io.path.writeBytes
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The files that the user points out (FDS-1.5). */
class DesktopFilesTest {
    private val folder = createTempDirectory("files")
    private val names = mutableListOf<String?>()

    @OptIn(kotlin.io.path.ExperimentalPathApi::class)
    @AfterTest
    fun end() = folder.deleteRecursively()

    private fun choosing(file: Path?) = DesktopFiles { file.also { _ -> names += it } }

    private val Path.rights get() = PosixFilePermissions.toString(getPosixFilePermissions())

    private fun Path.readableByAll() = Files.setPosixFilePermissions(this, PosixFilePermissions.fromString("rw-r--r--"))

    @Test
    fun aFileWithTheKeyIsForItsOwnerOnly() =
        runBlocking {
            val new = folder / "new.json"
            assertEquals(SaveResult.SAVED, choosing(new).save("van.json", "text é", isPrivate = true))
            assertEquals("text é" to "rw-------", new.readText() to new.rights)
            // One that everybody could read already
            val old = (folder / "old.json").apply { writeText("something longer than the text") }
            old.readableByAll()
            choosing(old).save("van.json", "text", isPrivate = true)
            assertEquals("text" to "rw-------", old.readText() to old.rights)
            old.readableByAll()
            choosing(old).save("van.json", "text", isPrivate = false)
            assertEquals("rw-r--r--", old.rights)
            assertEquals(listOf<String?>("van.json", "van.json", "van.json"), names)
        }

    @Test
    fun noChoiceAndNoRoomAreTwoThings() =
        runBlocking {
            assertEquals(SaveResult.CANCELLED, choosing(null).save("van.json", "text", isPrivate = true))
            val nowhere = folder / "missing" / "van.json"
            for (isPrivate in listOf(true, false)) {
                assertEquals(SaveResult.FAILED, choosing(nowhere).save("van.json", "text", isPrivate))
            }
        }

    @Test
    fun aFileIsReadWhenItCanBeAText() =
        runBlocking {
            assertNull(choosing(null).open())
            val file = folder / "van.json"
            file.writeText("text é")
            val read = choosing(file).open()
            assertEquals("van.json" to "text é", read?.name to read?.text)
            file.writeText("x".repeat(500_001))
            assertNull(choosing(file).open()?.text)
            file.writeBytes(byteArrayOf(0x30, 0x82.toByte(), 0xFF.toByte()))
            assertNull(choosing(file).open()?.text)
            assertNull(choosing((folder / "folder").createDirectory()).open()?.text)
            assertNull(choosing(folder / "missing").open()?.text)
        }

    @Test
    fun aReportIsOneZipFileForItsOwnerOnly() =
        runBlocking {
            val zip = folder / "report.zip"
            val files = listOf(ReportFile("report.txt", "text é"), ReportFile("events.log", ""))
            assertEquals(SaveResult.SAVED, choosing(zip).savePacked("report.zip", files))
            assertEquals("rw-------", zip.rights)
            ZipFile(zip.toFile()).use { packed ->
                val read =
                    packed.entries().toList().associate {
                        it.name to packed.getInputStream(it).readBytes().decodeToString()
                    }
                assertEquals(files.associate { it.name to it.text }, read)
            }
            assertEquals(SaveResult.CANCELLED, choosing(null).savePacked("report.zip", files))
            assertEquals(SaveResult.FAILED, choosing(folder / "missing" / "a.zip").savePacked("report.zip", files))
        }
}
