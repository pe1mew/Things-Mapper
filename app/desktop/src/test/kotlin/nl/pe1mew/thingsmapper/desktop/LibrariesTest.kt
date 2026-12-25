// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What *About* says of the work of others (TC-SO-09). */
class LibrariesTest {
    private val named =
        File("../../lib/ui/src/commonMain/composeResources/files/libraries.txt")
            .readLines()
            .filterNot { it.startsWith("#") || it.isBlank() }
            .flatMap {
                it
                    .split('|')
                    .last()
                    .trim()
                    .split(' ')
            }.filter { it.isNotEmpty() }
    private val shipped = System.getProperty("shippedGroups").split(',').filterNot { it.startsWith("nl.pe1mew.") }

    private fun String.covers(group: String) = group == this || group.startsWith("$this.")

    @Test
    fun namesEveryLibraryInThePackage() {
        assertTrue("com.hivemq" in shipped, "$shipped")
        assertEquals(emptyList(), shipped.filterNot { group -> named.any { it.covers(group) } })
    }

    @Test
    fun namesNoneThatIsNotInIt() =
        assertEquals(emptyList(), named.filterNot { name -> shipped.any { name.covers(it) } })
}
