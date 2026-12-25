// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import java.nio.channels.FileChannel
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/**
 * Only one copy of the app runs for a user: a second one would close the session of the first as interrupted, and
 * send its uploads again. The system lets go of the lock when the process ends, however it ends.
 */
internal class InstanceLock private constructor(
    private val channel: FileChannel,
) : AutoCloseable {
    override fun close() = channel.close()

    companion object {
        /** Null while another copy holds it. */
        fun take(file: Path): InstanceLock? {
            Files.createDirectories(file.toAbsolutePath().parent)
            val channel = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE)
            val lock =
                try {
                    channel.tryLock()
                } catch (_: OverlappingFileLockException) {
                    null
                }
            if (lock == null) channel.close()
            return lock?.let { InstanceLock(channel) }
        }
    }
}
