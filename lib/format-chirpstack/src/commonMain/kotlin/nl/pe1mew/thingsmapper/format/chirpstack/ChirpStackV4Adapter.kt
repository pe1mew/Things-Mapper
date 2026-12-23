// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.chirpstack

import nl.pe1mew.thingsmapper.core.CodingRate
import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Eui
import nl.pe1mew.thingsmapper.core.Hz
import nl.pe1mew.thingsmapper.core.IgnoreReason
import nl.pe1mew.thingsmapper.core.JsonFields
import nl.pe1mew.thingsmapper.core.Modulation
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.ParseError
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.ParsedUplink
import nl.pe1mew.thingsmapper.core.PayloadPosition
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.UplinkAdapter
import nl.pe1mew.thingsmapper.core.error
import nl.pe1mew.thingsmapper.core.eui
import nl.pe1mew.thingsmapper.core.gatewayLocation
import nl.pe1mew.thingsmapper.core.jsonObject
import nl.pe1mew.thingsmapper.core.time

/** Reads `UplinkEvent` messages of ChirpStack v4 in their JSON form (FDS §3.2.2). */
public object ChirpStackV4Adapter : UplinkAdapter {
    private val topic = Regex(".*application/[^/]+/device/([^/]+)/event/[^/]+")
    private const val CRC_OK = "CRC_OK"

    override val type: NetworkServerType = NetworkServerType.CHIRPSTACK_V4

    override fun topics(profile: Profile): List<String> {
        profile.topicOverride?.let { return listOf(it) }
        val devices = if (profile.allNodes) listOf("+") else profile.deviceIds.map(String::lowercase)
        val prefix = profile.topicPrefix.orEmpty()
        return devices.map { "${prefix}application/${profile.applicationId}/device/$it/event/up" }
    }

    override fun deviceOf(raw: RawMessage): String? =
        raw.topic
            ?.let(topic::matchEntire)
            ?.groupValues
            ?.get(1)
            ?: raw.jsonObject()?.let { JsonFields(it).child("deviceInfo").text("devEui") }

    override fun parse(
        raw: RawMessage,
        profile: Profile,
    ): ParseResult {
        val event = raw.jsonObject()?.let(::JsonFields) ?: return raw.error(ParseError.NOT_JSON)
        val info = event.child("deviceInfo")
        val device =
            DeviceIds(
                appId = info.text("applicationName") ?: info.text("applicationId"),
                devId = info.text("deviceName"),
                devEui = info.eui("devEui"),
            )
        return when {
            "devEUI" in event -> raw.error(ParseError.CHIRPSTACK_V3)
            device.devEui == null -> raw.error(ParseError.NO_DEVICE)
            "rxInfo" !in event && "fCnt" !in event -> ParseResult.Ignored(IgnoreReason.NO_UPLINK)
            else -> ParseResult.Parsed(uplink(event, device, profile, raw.receivedAt), event.malformed)
        }
    }

    private fun uplink(
        event: JsonFields,
        device: DeviceIds,
        profile: Profile,
        arrival: EpochNanos,
    ): ParsedUplink {
        val networkId =
            profile.networkName
                ?.trim()
                ?.ifEmpty { null }
                ?.let { "NS_CHIRP://$it" }
        val rxInfo =
            event
                .children("rxInfo")
                // Absent from older versions, and then there is nothing against it
                .filter { (it.text("crcStatus") ?: CRC_OK) == CRC_OK }
        val receptions = rxInfo.mapNotNull { reception(it, networkId) }
        val time = event.time("time") ?: receptions.firstNotNullOfOrNull { it.time }
        return ParsedUplink(
            device = device,
            time = time ?: arrival,
            receptionTime = receptionTime(rxInfo, time),
            radio = radio(event.child("txInfo")),
            receptions = receptions.map { if (it.time == null) it.copy(time = time ?: arrival) else it },
            nodePosition = PayloadPosition.find(event.element("object")),
            networkId = networkId,
            fPort = event.int("fPort"),
            fCnt = event.long("fCnt"),
            timeEstimated = time == null || receptions.any { it.time == null },
        )
    }

    /**
     * The event has the time of a gateway with GPS if there is one. Else it has the clock of any gateway,
     * perhaps in whole seconds, or the end of the wait for copies; then the server's own clock is better.
     */
    private fun receptionTime(
        rxInfo: List<JsonFields>,
        eventTime: EpochNanos?,
    ): EpochNanos? {
        val byGps = rxInfo.any { "timeSinceGpsEpoch" in it }
        val byServer = rxInfo.mapNotNull { it.time("nsTime") }.minOrNull()
        return if (byGps) eventTime else byServer ?: eventTime
    }

    private fun reception(
        item: JsonFields,
        networkId: String?,
    ): Reception? {
        val gatewayId = item.text("gatewayId") ?: return null
        return Reception(
            // As TTN Mapper names them, so that a gateway stays the same one there
            gatewayId = "eui-${gatewayId.lowercase()}",
            networkId = networkId,
            gatewayEui = Eui.parse(gatewayId),
            antennaIndex = item.int("antenna") ?: 0,
            time = item.time("gwTime") ?: item.time("time") ?: item.time("nsTime"),
            channelIndex = item.int("channel"),
            rssi = item.double("rssi")?.let(::Dbm),
            snr = item.double("snr")?.let(::Db),
            location = item.gatewayLocation(),
        )
    }

    private fun radio(txInfo: JsonFields): RadioParams {
        val modulation = txInfo.child("modulation")
        val frequency = txInfo.long("frequency")?.let(::Hz)
        val lora = modulation.child("lora")
        val lrFhss = modulation.child("lrFhss")
        return when {
            "lora" in modulation -> {
                RadioParams(
                    frequency = frequency,
                    modulation = Modulation.LORA,
                    bandwidth = lora.long("bandwidth")?.let(::Hz),
                    spreadingFactor = lora.int("spreadingFactor"),
                    codingRate = lora.text("codeRate")?.let(CodingRate::normalise),
                )
            }

            "fsk" in modulation -> {
                RadioParams(frequency, Modulation.FSK, bitRate = modulation.child("fsk").long("datarate"))
            }

            "lrFhss" in modulation -> {
                RadioParams(
                    frequency = frequency,
                    modulation = Modulation.LR_FHSS,
                    bandwidth = lrFhss.long("operatingChannelWidth")?.let(::Hz),
                    codingRate = lrFhss.text("codeRate")?.let(CodingRate::normalise),
                )
            }

            else -> {
                RadioParams(frequency)
            }
        }
    }
}
