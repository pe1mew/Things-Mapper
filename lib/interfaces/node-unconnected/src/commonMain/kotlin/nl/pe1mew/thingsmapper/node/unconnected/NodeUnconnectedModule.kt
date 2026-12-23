// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.node.unconnected

import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.InterfaceKind
import nl.pe1mew.thingsmapper.core.InterfaceModule

/**
 * A node that travels along without a connection to the mapper: the base case that every
 * build supports (TDS-3.20, REQ-NF-048). Its identity and send interval follow with WP-2.7.
 */
public object NodeUnconnectedModule : InterfaceModule {
    override val id: InterfaceId = InterfaceId("node-unconnected")
    override val kind: InterfaceKind = InterfaceKind.NODE
}
