// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal val start = EpochNanos(1_790_000_000_000_000_000)

internal fun at(seconds: Double): EpochNanos = start + seconds.seconds

internal fun at(seconds: Int): EpochNanos = at(seconds.toDouble())

/** A fix at [seconds] after [start]. */
internal fun fix(
    seconds: Double,
    accuracyM: Double? = 4.0,
    source: PositionLabel = PositionLabel.GPS,
    lat: Double = 52.0,
    lon: Double = 6.0,
): Fix = Fix(at(seconds), lat, lon, source, accuracyM = accuracyM)

internal val window: Duration = 10.seconds

internal fun reception(
    rssi: Double?,
    snr: Double? = null,
    viaPacketBroker: Boolean = false,
    location: GatewayLocation? = null,
) = Reception(
    gatewayId = "eui-b827ebfffe123456",
    networkId = "NS_TTS_V3://ttn@000013",
    rssi = rssi?.let(::Dbm),
    snr = snr?.let(::Db),
    viaPacketBroker = viaPacketBroker,
    location = location,
)

internal fun uplink(
    receptions: List<Reception> = listOf(reception(-90.0)),
    nodePosition: NodePosition = NodePosition.Missing(NoPositionReason.NOT_DECODED),
    receptionTime: EpochNanos? = start,
) = ParsedUplink(
    device = DeviceIds("app", "node-1", Eui.parse("70b3d57ed0000001")),
    time = at(1),
    receptionTime = receptionTime,
    radio = RadioParams(Hz(868_100_000), Modulation.LORA, Hz(125_000), spreadingFactor = 7, codingRate = "4/5"),
    receptions = receptions,
    nodePosition = nodePosition,
    networkId = "NS_TTS_V3://ttn@000013",
    fCnt = 42,
)

internal fun session(experiment: String? = null) =
    Session(
        id = SessionId("s1"),
        profileId = ProfileId("p1"),
        profileName = "TTN",
        installationId = InstallationId("a1b2c3"),
        platform = "test",
        appVersion = "0",
        userAgent = "ThingsMapper/0 (test)",
        startedAt = start,
        experimentName = experiment,
    )

internal fun measurement(
    uplink: ParsedUplink = uplink(),
    placement: Placement = Placement(position = null),
    session: Session = session(),
) = Measurement.of(uplink, placement, session, Measurement.Origin(MeasurementId("m1"), BindingId("b1"), at(2)))
