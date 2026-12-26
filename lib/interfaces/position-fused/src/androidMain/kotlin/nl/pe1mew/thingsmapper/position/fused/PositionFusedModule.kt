// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.fused

import nl.pe1mew.thingsmapper.core.InterfaceDeps
import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionSource
import nl.pe1mew.thingsmapper.core.PositionSourceModule
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.phone.position.PhoneContext

/** The position that Google Play services make out of all that the phone receives (TDS-3.30). */
public object PositionFusedModule : PositionSourceModule {
    override val id: InterfaceId = InterfaceId("position-fused")
    override val label: PositionLabel = PositionLabel.FUSED

    override fun source(
        port: ReceiverPort?,
        deps: InterfaceDeps,
    ): PositionSource = FusedSource(PhoneContext.current)
}
