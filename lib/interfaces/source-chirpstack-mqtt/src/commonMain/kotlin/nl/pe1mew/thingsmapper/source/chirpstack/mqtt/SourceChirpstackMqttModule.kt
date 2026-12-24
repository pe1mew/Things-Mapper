// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.source.chirpstack.mqtt

import nl.pe1mew.thingsmapper.core.InterfaceDeps
import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.LinkPort
import nl.pe1mew.thingsmapper.core.NetworkSourceModule
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileFieldSpec
import nl.pe1mew.thingsmapper.core.ReconnectingLink
import nl.pe1mew.thingsmapper.core.UplinkAdapter
import nl.pe1mew.thingsmapper.core.mqttConfig
import nl.pe1mew.thingsmapper.format.chirpstack.ChirpStackV4Adapter
import nl.pe1mew.thingsmapper.format.chirpstack.chirpStackV4Fields

/** ChirpStack v4 over MQTT (TDS-3.17). */
public object SourceChirpstackMqttModule : NetworkSourceModule {
    override val id: InterfaceId = InterfaceId("source-chirpstack-mqtt")
    override val adapter: UplinkAdapter = ChirpStackV4Adapter
    override val fields: ProfileFieldSpec = chirpStackV4Fields

    override fun config(profile: Profile): LinkConfig = adapter.mqttConfig(profile, profile.username)

    override fun link(deps: InterfaceDeps): LinkPort = ReconnectingLink(deps.mqtt, deps.clock)
}
