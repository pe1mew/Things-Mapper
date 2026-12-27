// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class SharedFilesTest {
    private val root = Files.createTempDirectory("shared").toFile()
    private var now = System.currentTimeMillis()
    private val files = SharedFiles(root.resolve("shared")) { now }

    @AfterTest
    fun clean() {
        root.deleteRecursively()
    }

    @Test
    fun twoWithOneNameAreTwoFiles() {
        val (one, two) = listOf("1", "2").map { files.put("a.json", it.toByteArray()) }
        assertEquals(listOf("a.json", "a.json"), listOf(one, two).map { it.name })
        assertEquals("1" to "2", one.readText() to two.readText())
    }

    /** One may have a key in it (FDS-1.5). */
    @Test
    fun nothingStaysLongerThanItIsNeeded() {
        files.tidy()
        val file = files.put("a.json", ByteArray(1))
        now += 50.minutes.inWholeMilliseconds
        files.tidy()
        assertTrue(file.exists())
        now += 15.minutes.inWholeMilliseconds
        files.tidy()
        assertFalse(file.exists())
        assertEquals(
            emptyList(),
            root
                .resolve("shared")
                .list()
                .orEmpty()
                .toList(),
        )
    }
}
