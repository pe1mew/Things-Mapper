// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import okio.Path
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.PosixFilePermissions

internal actual fun keepPrivate(file: Path) {
    // Windows, where only developers run this, has no such rights
    if ("posix" in file.toNioPath().fileSystem.supportedFileAttributeViews()) {
        Files.setPosixFilePermissions(file.toNioPath(), PosixFilePermissions.fromString("rw-------"))
    }
}

internal actual fun syncFolder(folder: Path) {
    if ("posix" in folder.toNioPath().fileSystem.supportedFileAttributeViews()) {
        FileChannel.open(folder.toNioPath(), StandardOpenOption.READ).use { it.force(true) }
    }
}
