// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import nl.pe1mew.thingsmapper.interfaces.InstalledInterfaces
import kotlin.test.Test
import kotlin.test.assertEquals

class InstalledInterfacesTest {
    @Test
    fun holdsTheListOfTheBuildFile() {
        val expected =
            listOf(
                "node-unconnected",
                "position-serial",
                "source-chirpstack-mqtt",
                "source-tts-mqtt",
            ) +
                listOf("target-custom-v3", "target-custom-v4", "target-ttnmapper-chirpstack", "target-ttnmapper-tts")
        assertEquals(expected, InstalledInterfaces.all.map { it.id.value })
    }
}
