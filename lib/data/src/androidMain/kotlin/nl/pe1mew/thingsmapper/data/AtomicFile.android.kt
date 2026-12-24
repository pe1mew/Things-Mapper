// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import okio.Path
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption

/** The folder of an app is closed to every other app. */
internal actual fun keepPrivate(file: Path) = Unit

internal actual fun syncFolder(folder: Path) {
    FileChannel.open(folder.toNioPath(), StandardOpenOption.READ).use { it.force(true) }
}
