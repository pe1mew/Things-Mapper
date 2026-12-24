// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileTest {
    /** REQ-F-191: only when each node is known to send its own position the app needs no receiver. */
    @Test
    fun theAppNeedsAPositionUnlessEveryNodeSendsItsOwn() {
        val byNode = NodeMode(PositionMode.NODE, setByUser = false)
        val one = Profile(ProfileId("p"), "TTN", NetworkServerType.TTS_V3, "host", 8883, deviceIds = listOf("node-1"))
        assertTrue(one.usesAppPosition)
        val own = one.withMode("NODE-1", byNode)
        assertFalse(own.usesAppPosition)
        assertTrue(own.copy(deviceIds = listOf("node-1", "node-2")).usesAppPosition)
        assertTrue(own.copy(allNodes = true).usesAppPosition)
        assertTrue(own.copy(deviceIds = emptyList()).usesAppPosition)
    }
}
