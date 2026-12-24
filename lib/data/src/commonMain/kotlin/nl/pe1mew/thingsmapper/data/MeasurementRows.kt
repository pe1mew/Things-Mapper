// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import nl.pe1mew.thingsmapper.core.BindingId
import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Eui
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.GatewayLocation
import nl.pe1mew.thingsmapper.core.Hz
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.MeasurementFlag
import nl.pe1mew.thingsmapper.core.MeasurementId
import nl.pe1mew.thingsmapper.core.Modulation
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.Position
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionMethod
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.data.db.Fix as FixRow
import nl.pe1mew.thingsmapper.data.db.Measurement as MeasurementRow
import nl.pe1mew.thingsmapper.data.db.Reception as ReceptionRow

internal fun Measurement.toRow() =
    MeasurementRow(
        id = id.value,
        session_id = sessionId.value,
        binding_id = bindingId.value,
        received_at = receivedAt.value,
        network_id = networkId,
        app_id = device.appId,
        dev_id = device.devId,
        dev_eui = device.devEui?.value,
        time = time.value,
        reception_time = receptionTime?.value,
        f_port = fPort?.toLong(),
        f_cnt = fCnt,
        frequency = radio.frequency?.value,
        modulation = radio.modulation?.name,
        bandwidth = radio.bandwidth?.value,
        spreading_factor = radio.spreadingFactor?.toLong(),
        bit_rate = radio.bitRate,
        coding_rate = radio.codingRate,
        lat = position?.lat,
        lon = position?.lon,
        alt = position?.alt,
        accuracy_m = position?.accuracyM,
        hdop = position?.hdop,
        satellites = position?.satellites?.toLong(),
        speed = position?.speed,
        bearing = position?.bearing,
        fix_time = position?.fixTime?.value,
        position_source = position?.source?.label,
        position_age_ms = positionAgeMs,
        position_method = position?.method?.name,
        no_position_reason = noPositionReason?.name,
        delivery_delay_ms = deliveryDelayMs,
        best_level = bestLevel?.value,
        pb_only = pbOnly.toLong(),
        experiment = experiment,
        flags = flags.sumOf { it.bit },
    )

internal fun MeasurementRow.toModel(receptions: List<Reception>) =
    Measurement(
        id = MeasurementId(id),
        sessionId = SessionId(session_id),
        bindingId = BindingId(binding_id),
        receivedAt = EpochNanos(received_at),
        networkId = network_id,
        device = DeviceIds(app_id, dev_id, dev_eui?.let(Eui::parse)),
        time = EpochNanos(time),
        receptionTime = reception_time?.let(::EpochNanos),
        fPort = f_port?.toInt(),
        fCnt = f_cnt,
        radio =
            RadioParams(
                frequency = frequency?.let(::Hz),
                modulation = modulation?.let(Modulation::valueOf),
                bandwidth = bandwidth?.let(::Hz),
                spreadingFactor = spreading_factor?.toInt(),
                bitRate = bit_rate,
                codingRate = coding_rate,
            ),
        position = position(),
        positionAgeMs = position_age_ms,
        noPositionReason = no_position_reason?.let(NoPositionReason::valueOf),
        deliveryDelayMs = delivery_delay_ms,
        receptions = receptions,
        bestLevel = best_level?.let(::Dbm),
        pbOnly = pb_only != 0L,
        experiment = experiment,
        flags = MeasurementFlag.entries.filterTo(mutableSetOf()) { flags and it.bit != 0L },
    )

private fun MeasurementRow.position(): Position? =
    position_method?.let { method ->
        Position(
            fixTime = EpochNanos(checkNotNull(fix_time)),
            lat = checkNotNull(lat),
            lon = checkNotNull(lon),
            source = positionLabel(checkNotNull(position_source)),
            method = PositionMethod.valueOf(method),
            alt = alt,
            accuracyM = accuracy_m,
            hdop = hdop,
            satellites = satellites?.toInt(),
            speed = speed,
            bearing = bearing,
        )
    }

internal fun Reception.toRow(
    measurement: MeasurementId,
    index: Int,
) = ReceptionRow(
    measurement_id = measurement.value,
    idx = index.toLong(),
    network_id = networkId,
    gateway_id = gatewayId,
    gateway_eui = gatewayEui?.value,
    antenna = antennaIndex?.toLong(),
    time = time?.value,
    timestamp = timestamp,
    fine_timestamp = fineTimestamp,
    enc_fine_ts = encryptedFineTimestamp,
    enc_fine_ts_key = encryptedFineTimestampKeyId,
    channel = channelIndex?.toLong(),
    rssi = rssi?.value,
    signal_rssi = signalRssi?.value,
    snr = snr?.value,
    level = level?.value,
    gw_lat = location?.lat,
    gw_lon = location?.lon,
    gw_alt = location?.alt,
    gw_accuracy = location?.accuracyM,
    gw_location_source = location?.source,
    description = description,
    via_packet_broker = viaPacketBroker.toLong(),
)

internal fun ReceptionRow.toModel() =
    Reception(
        gatewayId = gateway_id,
        networkId = network_id,
        gatewayEui = gateway_eui?.let(Eui::parse),
        antennaIndex = antenna?.toInt(),
        time = time?.let(::EpochNanos),
        timestamp = timestamp,
        fineTimestamp = fine_timestamp,
        encryptedFineTimestamp = enc_fine_ts,
        encryptedFineTimestampKeyId = enc_fine_ts_key,
        channelIndex = channel?.toInt(),
        rssi = rssi?.let(::Dbm),
        signalRssi = signal_rssi?.let(::Dbm),
        snr = snr?.let(::Db),
        location =
            gatewayLocation(gw_lat, gw_lon)?.copy(alt = gw_alt, accuracyM = gw_accuracy, source = gw_location_source),
        description = description,
        viaPacketBroker = via_packet_broker != 0L,
    )

internal fun gatewayLocation(
    lat: Double?,
    lon: Double?,
): GatewayLocation? = if (lat != null && lon != null) GatewayLocation(lat, lon) else null

internal fun Fix.toRow(session: SessionId) =
    FixRow(
        session_id = session.value,
        fix_time = time.value,
        lat = lat,
        lon = lon,
        alt = alt,
        accuracy_m = accuracyM,
        hdop = hdop,
        satellites = satellites?.toLong(),
        speed = speed,
        bearing = bearing,
        source = source.label,
    )

internal fun FixRow.toModel() =
    Fix(
        time = EpochNanos(fix_time),
        lat = lat,
        lon = lon,
        source = positionLabel(source),
        alt = alt,
        accuracyM = accuracy_m,
        hdop = hdop,
        satellites = satellites?.toInt(),
        speed = speed,
        bearing = bearing,
    )

private fun positionLabel(label: String) = PositionLabel.entries.first { it.label == label }

internal fun Boolean.toLong() = if (this) 1L else 0L

/** Its place in `measurement.flags`; never to be changed, because databases hold it. */
private val MeasurementFlag.bit: Long
    get() =
        when (this) {
            MeasurementFlag.DUPLICATE -> 1
            MeasurementFlag.LATE -> 2
            MeasurementFlag.TIME_ESTIMATED -> 4
            MeasurementFlag.TIME_AT_ARRIVAL -> 8
            MeasurementFlag.TIME_UNSYNCED -> 16
        }
