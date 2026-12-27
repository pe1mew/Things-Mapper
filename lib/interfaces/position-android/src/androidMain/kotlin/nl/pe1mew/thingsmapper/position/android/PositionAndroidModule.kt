// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.android

import nl.pe1mew.thingsmapper.core.InterfaceDeps
import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionSource
import nl.pe1mew.thingsmapper.core.PositionSourceModule
import nl.pe1mew.thingsmapper.core.ReceiverPort
import nl.pe1mew.thingsmapper.phone.position.PhoneContext

/** The receiver in the phone, through Android itself and without a service of Google (TDS-3.29). */
public object PositionAndroidModule : PositionSourceModule {
    override val id: InterfaceId = InterfaceId("position-android")
    override val label: PositionLabel = PositionLabel.GPS
    override val approximate: (InterfaceDeps) -> PositionSource = { NetworkProviderSource(PhoneContext.current) }

    override fun source(
        port: ReceiverPort?,
        deps: InterfaceDeps,
    ): PositionSource = LocationManagerSource(PhoneContext.current)
}
