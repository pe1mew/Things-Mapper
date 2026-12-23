// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.tts

import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.Eui
import nl.pe1mew.thingsmapper.core.JsonFields
import nl.pe1mew.thingsmapper.core.NetId
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.eui
import nl.pe1mew.thingsmapper.core.gatewayLocation
import nl.pe1mew.thingsmapper.core.time

/** The hub between networks, which stands in the place of a gateway. */
private const val PACKET_BROKER = "packetbroker"

/** Forwarded from The Things Network v2, which had a network id of its own. */
private const val V2_TENANT = "ttnv2"
private const val V2_NETWORK = "thethingsnetwork.org"

/** `NS_TTS_V3://ttn@000013`; null without a usable net id. */
internal fun networkId(
    tenant: String?,
    netId: String?,
): String? = netId?.let(NetId::format)?.let { "NS_TTS_V3://${tenant.orEmpty()}@$it" }

/** An item of `rx_metadata` by the rules of FDS §3.3; null when it names no gateway. */
internal fun reception(
    item: JsonFields,
    homeNetwork: String?,
): Reception? {
    val ids = item.child("gateway_ids")
    val broker = item.child("packet_broker")
    val forwarded = "packet_broker" in item
    val gatewayId = broker.text("forwarder_gateway_id") ?: ids.text("gateway_id")
    // Only when the forwarder did not name its gateway does the name of the hub remain
    if (gatewayId == null || gatewayId == PACKET_BROKER) return null
    return Reception(
        gatewayId = gatewayId,
        networkId = if (forwarded) forwarderNetwork(broker) else homeNetwork,
        gatewayEui = broker.eui("forwarder_gateway_eui") ?: ids.eui("eui") ?: Eui.fromGatewayId(gatewayId),
        antennaIndex = item.int("antenna_index") ?: 0,
        time = item.time("time"),
        timestamp = item.long("timestamp"),
        fineTimestamp = item.long("fine_timestamp"),
        encryptedFineTimestamp = item.text("encrypted_fine_timestamp"),
        encryptedFineTimestampKeyId = item.text("encrypted_fine_timestamp_key_id"),
        channelIndex = item.int("channel_index"),
        rssi = (item.double("rssi") ?: item.double("channel_rssi"))?.let(::Dbm),
        signalRssi = item.double("signal_rssi")?.let(::Dbm),
        snr = item.double("snr")?.let(::Db),
        location = item.gatewayLocation(),
        viaPacketBroker = forwarded,
    )
}

private fun forwarderNetwork(broker: JsonFields): String? {
    val tenant = broker.text("forwarder_tenant_id")
    return if (tenant == V2_TENANT) V2_NETWORK else networkId(tenant, broker.text("forwarder_net_id"))
}
