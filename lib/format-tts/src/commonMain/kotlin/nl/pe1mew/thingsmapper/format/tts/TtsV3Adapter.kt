// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.tts

import nl.pe1mew.thingsmapper.core.CodingRate
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.EpochNanos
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
import nl.pe1mew.thingsmapper.core.UplinkAdapter
import nl.pe1mew.thingsmapper.core.error
import nl.pe1mew.thingsmapper.core.eui
import nl.pe1mew.thingsmapper.core.jsonObject
import nl.pe1mew.thingsmapper.core.time

/** Reads `ApplicationUp` messages of The Things Stack v3 (FDS §3.2.1). */
public object TtsV3Adapter : UplinkAdapter {
    private val topic = Regex("v3/[^/]+/devices/([^/]+)/.+")

    override val type: NetworkServerType = NetworkServerType.TTS_V3

    /** `application@tenant`, or only the application on a server with a single tenant (FDS-1.2). */
    public fun username(profile: Profile): String =
        listOfNotNull(profile.applicationId, profile.tenantId?.ifEmpty { null }).joinToString("@")

    override fun topics(profile: Profile): List<String> {
        profile.topicOverride?.let { return listOf(it) }
        val devices = if (profile.allNodes) listOf("+") else profile.deviceIds
        return devices.map { "v3/${username(profile)}/devices/$it/up" }
    }

    override fun deviceOf(raw: RawMessage): String? =
        raw.topic
            ?.let(topic::matchEntire)
            ?.groupValues
            ?.get(1)
            ?: raw.jsonObject()?.let { JsonFields(it).child("end_device_ids").text("device_id") }

    override fun parse(
        raw: RawMessage,
        profile: Profile,
    ): ParseResult {
        val message = raw.jsonObject()?.let(::JsonFields) ?: return raw.error(ParseError.NOT_JSON)
        val ids = message.child("end_device_ids")
        val device =
            DeviceIds(
                appId = ids.child("application_ids").text("application_id"),
                devId = ids.text("device_id"),
                devEui = ids.eui("dev_eui"),
            )
        return when {
            device.devId == null -> raw.error(ParseError.NO_DEVICE)
            message.isTrue("simulated") -> ParseResult.Ignored(IgnoreReason.SIMULATED)
            "uplink_message" !in message -> ParseResult.Ignored(IgnoreReason.NO_UPLINK)
            else -> ParseResult.Parsed(uplink(message, device, raw.receivedAt), message.malformed)
        }
    }

    private fun uplink(
        message: JsonFields,
        device: DeviceIds,
        arrival: EpochNanos,
    ): ParsedUplink {
        val uplink = message.child("uplink_message")
        val receptionTime = uplink.time("received_at")
        val time = message.time("received_at") ?: receptionTime
        val networkId = uplink.child("network_ids").run { networkId(text("tenant_id"), text("net_id")) }
        val receptions = uplink.children("rx_metadata").mapNotNull { reception(it, networkId) }
        return ParsedUplink(
            device = device,
            time = time ?: arrival,
            receptionTime = receptionTime ?: time,
            radio = radio(uplink.child("settings")),
            receptions = receptions.map { if (it.time == null) it.copy(time = time ?: arrival) else it },
            nodePosition = PayloadPosition.find(uplink.element("decoded_payload")),
            networkId = networkId,
            fPort = uplink.int("f_port"),
            // The server leaves out what is 0, as with the first uplink after a join
            fCnt = uplink.long("f_cnt") ?: 0,
            timeEstimated = time == null || receptions.any { it.time == null },
        )
    }

    private fun radio(settings: JsonFields): RadioParams {
        val rate = settings.child("data_rate")
        val frequency = settings.long("frequency")?.let(::Hz)
        val lora = rate.child("lora")
        val lrFhss = rate.child("lrfhss")
        return when {
            "lora" in rate -> {
                RadioParams(
                    frequency = frequency,
                    modulation = Modulation.LORA,
                    bandwidth = lora.long("bandwidth")?.let(::Hz),
                    spreadingFactor = lora.int("spreading_factor"),
                    // Newer versions moved it into `lora`
                    codingRate = (lora.text("coding_rate") ?: settings.text("coding_rate"))?.let(CodingRate::normalise),
                )
            }

            "fsk" in rate -> {
                RadioParams(frequency, Modulation.FSK, bitRate = rate.child("fsk").long("bit_rate"))
            }

            "lrfhss" in rate -> {
                RadioParams(
                    frequency = frequency,
                    modulation = Modulation.LR_FHSS,
                    bandwidth = lrFhss.long("operating_channel_width")?.let(::Hz),
                    codingRate = lrFhss.text("coding_rate")?.let(CodingRate::normalise),
                )
            }

            else -> {
                RadioParams(frequency)
            }
        }
    }
}
