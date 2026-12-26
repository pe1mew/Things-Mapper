// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.fused

import nl.pe1mew.thingsmapper.core.InterfaceKind
import nl.pe1mew.thingsmapper.core.InterfaceModule
import nl.pe1mew.thingsmapper.testing.InterfaceModuleContract
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PositionFusedModuleTest : InterfaceModuleContract() {
    override val module: InterfaceModule = PositionFusedModule

    @Test
    fun isAPositionSource() = assertEquals(InterfaceKind.POSITION_SOURCE, module.kind)

    /** Its points can be told from those of the receiver alone (REQ-F-032). */
    @Test
    fun itsFixesSayWhereTheyComeFrom() = assertEquals("fused", PositionFusedModule.label.label)

    @Test
    fun hasNoPort() = assertFalse(PositionFusedModule.hasPorts)
}
