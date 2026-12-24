// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.target.custom.v4

import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadResult
import nl.pe1mew.thingsmapper.core.UploadTargetModule
import nl.pe1mew.thingsmapper.testing.UploadTargetContract
import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TargetCustomV4ModuleTest : UploadTargetContract() {
    override val module: UploadTargetModule = TargetCustomV4Module
    override val carries: Set<NetworkServerType> = NetworkServerType.entries.toSet()

    /** A server of the user may answer with nothing (FDS-10.2). */
    @Test
    fun goesToTheServerOfTheUser() {
        assertNull(module.port.address)
        assertEquals(TargetId.CUSTOM, module.port.target)
        assertEquals(UploadResult.Done, module.port.classify(uploadAnswer(200)))
    }
}
