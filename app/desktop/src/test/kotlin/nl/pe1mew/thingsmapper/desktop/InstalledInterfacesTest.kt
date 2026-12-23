// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import nl.pe1mew.thingsmapper.interfaces.InstalledInterfaces
import kotlin.test.Test
import kotlin.test.assertEquals

class InstalledInterfacesTest {
    @Test
    fun holdsTheListOfTheBuildFile() {
        assertEquals(listOf("node-unconnected"), InstalledInterfaces.all.map { it.id.value })
    }
}
