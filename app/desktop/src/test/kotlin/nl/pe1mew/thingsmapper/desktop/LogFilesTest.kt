// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import nl.pe1mew.thingsmapper.core.LogLevel
import nl.pe1mew.thingsmapper.core.Redactor
import nl.pe1mew.thingsmapper.core.Secret
import java.nio.file.Files
import kotlin.io.path.fileSize
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readLines
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LogFilesTest {
    private val folder = Files.createTempDirectory("log")
    private val redactor = Redactor()

    @AfterTest
    fun clean() {
        folder.toFile().deleteRecursively()
    }

    @Test
    fun aLineHasNoSecretAndNoLineBreak() {
        redactor.remember(Secret("hunter2"))
        LogFiles(folder.resolve("a/b"), redactor).use {
            it.log(LogLevel.INFO, "mqtt") { "refused for hunter2\n2026 ERROR made up" }
            it.log(LogLevel.DEBUG, "mqtt") { "not asked for" }
            it.log(LogLevel.ERROR, "net", IllegalStateException("with hunter2")) { "failed" }
        }
        val lines = folder.resolve("a/b/thingsmapper.0.log").readLines()
        assertTrue(Regex("""\d{4}-\d\d-\d\dT[0-9:.]+Z INFO mqtt: refused for \*\*\*""").matches(lines[0]), lines[0])
        assertEquals("    2026 ERROR made up", lines[1])
        assertTrue(lines[2].endsWith("ERROR net: failed"), lines[2])
        assertEquals("    java.lang.IllegalStateException: with ***", lines[3])
        assertTrue(lines.drop(4).all { it.startsWith("    ") })
    }

    @Test
    fun theOldestFileGoes() {
        repeat(2) { round ->
            LogFiles(folder, redactor, size = 1000, count = 3).use { log ->
                repeat(100) { log.log(LogLevel.INFO, "test") { "line ${round * 100 + it}" } }
            }
        }
        val files = folder.listDirectoryEntries().sortedBy { it.name }
        assertEquals((0..2).map { "thingsmapper.$it.log" }, files.map { it.name })
        assertTrue(files.all { it.fileSize() <= 1100 })
        val numbers = files.reversed().flatMap { it.readLines() }.map { it.substringAfter("line ").toInt() }
        assertEquals((200 - numbers.size..<200).toList(), numbers)
    }
}
