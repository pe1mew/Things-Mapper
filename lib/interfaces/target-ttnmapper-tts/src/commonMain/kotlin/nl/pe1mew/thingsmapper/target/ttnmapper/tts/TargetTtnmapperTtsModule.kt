// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.target.ttnmapper.tts

import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.UploadTargetModule
import nl.pe1mew.thingsmapper.core.UploadTargetPort
import nl.pe1mew.thingsmapper.format.ingress.v4.IngressTarget

/** ttnmapper.org for measurements from networks of The Things Stack (TDS-3.22, REQ-F-080). */
public object TargetTtnmapperTtsModule : UploadTargetModule {
    override val id: InterfaceId = InterfaceId("target-ttnmapper-tts")
    override val port: UploadTargetPort = IngressTarget.ttnMapper(networks = "NS_TTS_V3://")
}
