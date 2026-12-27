// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

/** The copies that other apps may read, for as long as they need: a profile can have a key in it. */
internal class SharedFiles(
    private val root: File,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** Each in a folder of its own, as two may have the same name. */
    fun put(
        name: String,
        bytes: ByteArray,
    ): File {
        root.mkdirs()
        val folder = File.createTempFile("file", "", root).apply { delete() }
        folder.mkdirs()
        return folder.resolve(name).apply { writeBytes(bytes) }
    }

    /** A younger one may still be on its way: Android starts this app again for an app that reads late. */
    fun tidy() {
        val old = root.listFiles().orEmpty().filter { (now() - it.lastModified()).milliseconds >= KEPT }
        old.forEach { it.deleteRecursively() }
    }

    companion object {
        val KEPT: Duration = 1.hours
    }
}
