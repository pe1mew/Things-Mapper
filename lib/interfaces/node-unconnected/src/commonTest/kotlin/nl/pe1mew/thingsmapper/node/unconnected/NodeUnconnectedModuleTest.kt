// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.node.unconnected

import nl.pe1mew.thingsmapper.core.InterfaceModule
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NodeIdentity
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.testing.InterfaceModuleContract
import kotlin.test.Test
import kotlin.test.assertEquals

class NodeUnconnectedModuleTest : InterfaceModuleContract() {
    override val module: InterfaceModule = NodeUnconnectedModule

    @Test
    fun theProfileNamesTheNodes() {
        val mode = NodeMode(PositionMode.NODE, setByUser = true)
        val profile =
            Profile(ProfileId("p"), "TTN", NetworkServerType.TTS_V3, "host", 8883, deviceIds = listOf("a-1", "b-2"))
                .withMode("b-2", mode)
        val expected = listOf(NodeIdentity("a-1", null), NodeIdentity("b-2", mode))
        assertEquals(expected, NodeUnconnectedModule.nodes(profile).nodes)
    }
}
