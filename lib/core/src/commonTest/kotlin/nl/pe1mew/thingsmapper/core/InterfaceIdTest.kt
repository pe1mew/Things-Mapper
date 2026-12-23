// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class InterfaceIdTest {
    @Test
    fun acceptsTheNamesOfModules() {
        listOf("source-tts-mqtt", "node-unconnected", "target-custom-v3").forEach {
            assertEquals(it, InterfaceId(it).toString())
        }
    }

    @Test
    fun refusesOtherNames() {
        listOf("", "node", "Node-Unconnected", "node_unconnected", "node-", "node unconnected").forEach {
            assertFailsWith<IllegalArgumentException>(it) { InterfaceId(it) }
        }
    }

    @Test
    fun everyKindHasAPrefixOfItsOwnForNames() {
        val prefixes = InterfaceKind.entries.map { it.prefix }
        assertEquals(prefixes.distinct(), prefixes)
        prefixes.forEach { InterfaceId("$it-example") }
    }
}
