// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.target.ttnmapper.chirpstack

import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.UploadTargetModule
import nl.pe1mew.thingsmapper.core.UploadTargetPort
import nl.pe1mew.thingsmapper.format.ingress.v4.IngressTarget

/** ttnmapper.org for measurements from ChirpStack networks that have a name (TDS-3.23, REQ-F-024). */
public object TargetTtnmapperChirpstackModule : UploadTargetModule {
    override val id: InterfaceId = InterfaceId("target-ttnmapper-chirpstack")
    override val port: UploadTargetPort = IngressTarget.ttnMapper(networks = "NS_CHIRP://")
}
