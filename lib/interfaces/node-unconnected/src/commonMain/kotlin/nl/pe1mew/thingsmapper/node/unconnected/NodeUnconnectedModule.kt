// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.node.unconnected

import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.NodeIdentity
import nl.pe1mew.thingsmapper.core.NodeModule
import nl.pe1mew.thingsmapper.core.NodeSource
import nl.pe1mew.thingsmapper.core.Profile

/**
 * A node that travels along without a connection to the mapper: the base case that every
 * build supports (TDS-3.20, REQ-NF-048). All that is known of it stands in the profile.
 */
public object NodeUnconnectedModule : NodeModule {
    override val id: InterfaceId = InterfaceId("node-unconnected")

    override fun nodes(profile: Profile): NodeSource =
        object : NodeSource {
            override val nodes = profile.deviceIds.map { NodeIdentity(it, profile.modeOf(it)) }
        }
}
