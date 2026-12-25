// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.source.tts.mqtt

import nl.pe1mew.thingsmapper.core.HttpPort
import nl.pe1mew.thingsmapper.core.InterfaceDeps
import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.KeyLookup
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.LinkPort
import nl.pe1mew.thingsmapper.core.NetworkSourceModule
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileFieldSpec
import nl.pe1mew.thingsmapper.core.ReconnectingLink
import nl.pe1mew.thingsmapper.core.UplinkAdapter
import nl.pe1mew.thingsmapper.core.mqttConfig
import nl.pe1mew.thingsmapper.format.tts.TtsKeyLookup
import nl.pe1mew.thingsmapper.format.tts.TtsV3Adapter
import nl.pe1mew.thingsmapper.format.tts.ttsV3Fields

/** The Things Stack v3 over MQTT (TDS-3.16). */
public object SourceTtsMqttModule : NetworkSourceModule {
    override val id: InterfaceId = InterfaceId("source-tts-mqtt")
    override val adapter: UplinkAdapter = TtsV3Adapter
    override val fields: ProfileFieldSpec = ttsV3Fields

    override fun config(profile: Profile): LinkConfig = adapter.mqttConfig(profile, TtsV3Adapter.username(profile))

    override fun keyLookup(http: HttpPort): KeyLookup = TtsKeyLookup(http)

    override fun link(deps: InterfaceDeps): LinkPort = ReconnectingLink(deps.mqtt, deps.clock)
}
