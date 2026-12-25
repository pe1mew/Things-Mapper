// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.core.ReportFile
import nl.pe1mew.thingsmapper.ui.ChosenFile
import nl.pe1mew.thingsmapper.ui.SaveResult
import nl.pe1mew.thingsmapper.ui.UserFiles
import java.awt.FileDialog
import java.awt.Frame
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.exists
import kotlin.io.path.fileSize
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.setPosixFilePermissions
import kotlin.io.path.writeBytes

/** The files that the user points out on this computer; [ask] shows the dialog. */
internal class DesktopFiles(
    /** With a name to save under, or null to open a file. Null when the user has chosen none. */
    private val ask: suspend (name: String?) -> Path? = ::askInDialog,
) : UserFiles {
    override suspend fun open(): ChosenFile? {
        val file = ask(null) ?: return null
        return withContext(Dispatchers.IO) { ChosenFile(file.name, read(file)) }
    }

    private fun read(file: Path): String? =
        try {
            // Not a device or a pipe, which may never end
            if (file.isRegularFile() && file.fileSize() <= MOST_BYTES) Files.readString(file) else null
        } catch (_: IOException) {
            // As well when it is no text at all
            null
        }

    override suspend fun save(
        name: String,
        text: String,
        isPrivate: Boolean,
    ): SaveResult = write(name, isPrivate) { text.encodeToByteArray() }

    override suspend fun savePacked(
        name: String,
        files: List<ReportFile>,
    ): SaveResult = write(name, isPrivate = true) { packed(files) }

    private suspend fun write(
        name: String,
        isPrivate: Boolean,
        content: () -> ByteArray,
    ): SaveResult {
        val file = ask(name) ?: return SaveResult.CANCELLED
        return withContext(Dispatchers.IO) {
            try {
                if (isPrivate) keepPrivate(file)
                file.writeBytes(content())
                SaveResult.SAVED
            } catch (_: IOException) {
                SaveResult.FAILED
            }
        }
    }

    private fun packed(files: List<ReportFile>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            for (file in files) {
                zip.putNextEntry(ZipEntry(file.name))
                zip.write(file.text.encodeToByteArray())
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    /** Before the key is in it. A USB stick knows no such rights, and the user has chosen it. */
    private fun keepPrivate(file: Path) {
        if (!file.exists()) Files.createFile(file)
        try {
            file.setPosixFilePermissions(PosixFilePermissions.fromString("rw-------"))
        } catch (_: UnsupportedOperationException) {
            // Such as Windows
        } catch (_: IOException) {
            // Such as FAT
        }
    }

    private companion object {
        /** A profile takes a few kilobytes, a list of certificates some hundreds. */
        const val MOST_BYTES = 500_000L
    }
}

/** The dialog of the desktop itself. It waits on the thread of the windows, which goes on drawing in the meantime. */
private suspend fun askInDialog(name: String?): Path? =
    withContext(Dispatchers.Main) {
        val mode = if (name == null) FileDialog.LOAD else FileDialog.SAVE
        val dialog = FileDialog(Frame.getFrames().firstOrNull { it.isShowing }, "Things Mapper", mode) // no text
        dialog.file = name
        dialog.isVisible = true
        dialog.file?.let { Path.of(dialog.directory.orEmpty(), it) }
    }
