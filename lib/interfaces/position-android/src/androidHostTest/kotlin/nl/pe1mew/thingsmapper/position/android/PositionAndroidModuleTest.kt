// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.android

import nl.pe1mew.thingsmapper.core.InterfaceKind
import nl.pe1mew.thingsmapper.core.InterfaceModule
import nl.pe1mew.thingsmapper.testing.InterfaceModuleContract
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PositionAndroidModuleTest : InterfaceModuleContract() {
    override val module: InterfaceModule = PositionAndroidModule

    @Test
    fun isAPositionSource() = assertEquals(InterfaceKind.POSITION_SOURCE, module.kind)

    /** So the user has nothing to choose before the first session (FDS-4.1). */
    @Test
    fun theReceiverOfAPhoneHasNoPort() = assertFalse(PositionAndroidModule.hasPorts)
}
