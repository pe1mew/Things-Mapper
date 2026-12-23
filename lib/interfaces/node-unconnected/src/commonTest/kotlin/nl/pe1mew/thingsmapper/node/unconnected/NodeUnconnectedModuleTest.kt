// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.node.unconnected

import nl.pe1mew.thingsmapper.core.InterfaceModule
import nl.pe1mew.thingsmapper.testing.InterfaceModuleContract

class NodeUnconnectedModuleTest : InterfaceModuleContract() {
    override val module: InterfaceModule = NodeUnconnectedModule
}
