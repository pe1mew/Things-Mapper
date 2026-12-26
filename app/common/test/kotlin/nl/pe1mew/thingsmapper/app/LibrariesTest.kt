// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.app

import nl.pe1mew.thingsmapper.interfaces.InstalledInterfaces
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What *About* says of the work of others (TC-SO-09), of every application: its shells share this test. */
class LibrariesTest {
    /** Where, and which Maven groups. */
    private val lines =
        File("../../lib/ui/src/commonMain/composeResources/files/libraries.txt")
            .readLines()
            .filterNot { it.startsWith("#") || it.isBlank() }
            .map { line -> line.split('|').takeLast(2).map { it.trim().split(' ') } }
    private val modules = InstalledInterfaces.all.map { it.id.value }.toSet()
    private val here =
        setOfNotNull(
            "all",
            if ("position-android" in modules) "android" else "computer",
            "play".takeIf { "position-fused" in modules },
        )
    private val named =
        lines
            .filter { (places) -> places.any(here::contains) }
            .flatMap { (_, groups) -> groups }
            .filter { it.isNotEmpty() }
    private val shipped =
        checkNotNull(System.getProperty("shippedGroups")).split(',').filterNot {
            it.startsWith("nl.pe1mew.")
        }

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
