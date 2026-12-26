// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import nl.pe1mew.thingsmapper.core.ReportFile
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** One ZIP file with these in it. */
public fun List<ReportFile>.packed(): ByteArray {
    val bytes = ByteArrayOutputStream()
    ZipOutputStream(bytes).use { zip ->
        for (file in this) {
            zip.putNextEntry(ZipEntry(file.name))
            zip.write(file.text.encodeToByteArray())
            zip.closeEntry()
        }
    }
    return bytes.toByteArray()
}
