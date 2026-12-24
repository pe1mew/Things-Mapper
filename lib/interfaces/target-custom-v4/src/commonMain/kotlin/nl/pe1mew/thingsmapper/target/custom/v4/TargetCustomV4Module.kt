// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.target.custom.v4

import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.UploadTargetModule
import nl.pe1mew.thingsmapper.core.UploadTargetPort
import nl.pe1mew.thingsmapper.format.ingress.v4.IngressTarget

/** The user's own server, in the format of TTN Mapper (TDS-3.25, FDS-10.4). */
public object TargetCustomV4Module : UploadTargetModule {
    override val id: InterfaceId = InterfaceId("target-custom-v4")
    override val port: UploadTargetPort = IngressTarget.custom()
}
