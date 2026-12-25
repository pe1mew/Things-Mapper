// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import java.nio.file.Files
import kotlin.io.path.createFile
import kotlin.io.path.div
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionBusTest {
    private val runtime = Files.createTempDirectory("runtime")

    @AfterTest
    fun clean() {
        runtime.toFile().deleteRecursively()
    }

    private fun bus(environment: Map<String, String>) = SecretServiceKeyring.sessionBus(environment::get)

    @Test
    fun isWhereTheSystemSaysItIs() {
        val folder = mapOf("XDG_RUNTIME_DIR" to "$runtime")
        assertEquals("unix:path=/x", bus(folder + ("DBUS_SESSION_BUS_ADDRESS" to "unix:path=/x")))
        assertNull(bus(folder))
        (runtime / "bus").createFile()
        assertEquals("unix:path=$runtime/bus", bus(folder))
        assertEquals("unix:path=$runtime/bus", bus(folder + ("DBUS_SESSION_BUS_ADDRESS" to "")))
    }

    /** Then nothing is asked, least of all the network for the name of this computer. */
    @Test
    fun isNotLookedForWithoutThat() {
        assertNull(bus(emptyMap()))
        assertNull(SecretServiceKeyring.open(null))
    }
}
