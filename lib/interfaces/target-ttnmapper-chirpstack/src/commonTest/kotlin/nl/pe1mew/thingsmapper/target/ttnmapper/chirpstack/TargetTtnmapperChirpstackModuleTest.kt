// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.target.ttnmapper.chirpstack

import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadResult
import nl.pe1mew.thingsmapper.core.UploadTargetModule
import nl.pe1mew.thingsmapper.testing.UploadTargetContract
import nl.pe1mew.thingsmapper.testing.uploadAnswer
import kotlin.test.Test
import kotlin.test.assertEquals

class TargetTtnmapperChirpstackModuleTest : UploadTargetContract() {
    override val module: UploadTargetModule = TargetTtnmapperChirpstackModule
    override val carries: Set<NetworkServerType> = setOf(NetworkServerType.CHIRPSTACK_V4)

    /** The real service, always the same; it confirms every upload, so silence is no success (FDS-10.2). */
    @Test
    fun goesToTtnMapper() {
        assertEquals("https://integrations.ttnmapper.org/android/v4/", module.port.address)
        assertEquals(TargetId.TTNMAPPER, module.port.target)
        assertEquals(UploadResult.UnexpectedAnswer, module.port.classify(uploadAnswer(200)))
    }
}
