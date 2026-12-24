// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.target.custom.v3

import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.UploadTargetModule
import nl.pe1mew.thingsmapper.core.UploadTargetPort

/** The user's own server, with uplink messages like those of The Things Stack (TDS-3.24, FDS-10.6). */
public object TargetCustomV3Module : UploadTargetModule {
    override val id: InterfaceId = InterfaceId("target-custom-v3")
    override val port: UploadTargetPort = UplinkMessageTarget
}
