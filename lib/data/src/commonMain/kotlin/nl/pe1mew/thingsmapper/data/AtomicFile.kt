// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import okio.FileSystem
import okio.Path
import okio.SYSTEM
import okio.use

/** A small text file that a power cut leaves either as it was or as it should be (TDS-5.3). */
internal class AtomicFile(
    private val path: Path,
) {
    private val files = FileSystem.SYSTEM

    /** Null without a file. */
    fun read(): String? = if (files.exists(path)) files.read(path) { readUtf8() } else null

    /** Only the user of this computer who runs the program can read the file. */
    fun write(text: String) {
        val folder = checkNotNull(path.parent) { "$path has no folder" }
        files.createDirectories(folder)
        val fresh = folder / "${path.name}.new"
        files.delete(fresh)
        files.write(fresh, mustCreate = true) {}
        keepPrivate(fresh)
        files.openReadWrite(fresh).use { file ->
            val bytes = text.encodeToByteArray()
            file.write(0, bytes, 0, bytes.size)
            file.flush()
        }
        files.atomicMove(fresh, path)
        syncFolder(folder)
    }
}

/** Takes the right to read [file] from everybody but its owner. */
internal expect fun keepPrivate(file: Path)

/** Makes a new name in [folder] survive a power cut. */
internal expect fun syncFolder(folder: Path)
