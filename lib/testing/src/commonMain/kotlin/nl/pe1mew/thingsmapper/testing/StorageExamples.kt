// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

@file:Suppress("MagicNumber") // examples

package nl.pe1mew.thingsmapper.testing

import nl.pe1mew.thingsmapper.core.BindingId
import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Eui
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.GatewayLocation
import nl.pe1mew.thingsmapper.core.Hz
import nl.pe1mew.thingsmapper.core.InstallationId
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.MeasurementFlag
import nl.pe1mew.thingsmapper.core.MeasurementId
import nl.pe1mew.thingsmapper.core.Modulation
import nl.pe1mew.thingsmapper.core.OutboxItem
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.Position
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionMethod
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.Session
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.TargetId
import kotlin.time.Duration.Companion.seconds

public val EXAMPLE_START: EpochNanos = EpochNanos(1_790_000_000_000_000_000)

/** A time [seconds] after [EXAMPLE_START]. */
public fun exampleTime(seconds: Int): EpochNanos = EXAMPLE_START + seconds.seconds

public fun exampleSession(
    id: String = "session-1",
    startedAt: EpochNanos = EXAMPLE_START,
    profile: String? = "profile-1",
): Session =
    Session(
        id = SessionId(id),
        profileId = profile?.let(::ProfileId),
        profileName = "TTN",
        installationId = InstallationId("0b0f6b1e-6f0b-4c55-9d0a-0f5a3a3f1d11"),
        platform = "test",
        appVersion = "0.1.0",
        userAgent = "ThingsMapper/0.1.0 (test)",
        startedAt = startedAt,
        experimentName = "it's \"quoted\"; ü",
    )

public fun exampleFix(
    seconds: Int,
    lat: Double = 52.0,
): Fix =
    Fix(
        time = exampleTime(seconds),
        lat = lat,
        lon = -5.123456789012345,
        source = PositionLabel.NMEA,
        alt = -3.5,
        accuracyM = 4.25,
        hdop = 0.9,
        satellites = 11,
        speed = 13.9,
        bearing = 271.5,
    )

public fun exampleReception(gateway: String = "eui-b827ebfffe123456"): Reception =
    Reception(
        gatewayId = gateway,
        networkId = "NS_TTS_V3://ttn@000013",
        gatewayEui = Eui.fromGatewayId(gateway),
        antennaIndex = 1,
        time = exampleTime(1),
        timestamp = 4_294_967_295,
        fineTimestamp = 999_999_999,
        encryptedFineTimestamp = "c2VjcmV0",
        encryptedFineTimestampKeyId = "7",
        channelIndex = 3,
        rssi = Dbm(-101.5),
        signalRssi = Dbm(-104.0),
        snr = Db(-7.25),
        location = GatewayLocation(52.1, 5.2, alt = 30.0, accuracyM = 12.0, source = "SOURCE_REGISTRY"),
        description = "on the church",
        viaPacketBroker = true,
    )

public fun examplePosition(method: PositionMethod = PositionMethod.INTERPOLATED): Position =
    Position(
        fixTime = exampleTime(1),
        lat = 52.123456789012345,
        lon = 5.5,
        source = PositionLabel.GPS,
        method = method,
        alt = 12.5,
        accuracyM = 3.0,
        hdop = 0.8,
        satellites = 9,
        speed = 27.7,
        bearing = 90.0,
    )

/** A measurement with a value in every field; its id makes the order of measurements of one time. */
public fun exampleMeasurement(
    id: String = "m-1",
    session: String = "session-1",
    seconds: Int = 1,
    position: Position? = examplePosition(),
    receptions: List<Reception> = listOf(exampleReception(), exampleReception("gw-2")),
): Measurement =
    Measurement(
        id = MeasurementId(id),
        sessionId = SessionId(session),
        bindingId = BindingId("binding-1"),
        receivedAt = exampleTime(seconds + 1),
        networkId = "NS_TTS_V3://ttn@000013",
        device = DeviceIds("app", "node-1", Eui.parse("70B3D57ED0000001")),
        time = exampleTime(seconds),
        receptionTime = exampleTime(seconds),
        fPort = 2,
        fCnt = 4_000_000_000,
        radio =
            RadioParams(Hz(868_100_000), Modulation.LORA, Hz(125_000), spreadingFactor = 12, bitRate = 250, "4/5"),
        position = position,
        positionAgeMs = 400,
        noPositionReason = null,
        deliveryDelayMs = 1000,
        receptions = receptions,
        bestLevel = receptions.mapNotNull { it.level }.maxOrNull(),
        pbOnly = receptions.isNotEmpty(),
        experiment = "experiment",
        flags = MeasurementFlag.entries.toSet(),
    )

public fun exampleItem(
    measurement: String = "m-1",
    target: TargetId = TargetId.CUSTOM,
    state: OutboxState = OutboxState.PENDING,
    nextAttemptAt: EpochNanos = EXAMPLE_START,
): OutboxItem = OutboxItem(MeasurementId(measurement), target, state, nextAttemptAt)
