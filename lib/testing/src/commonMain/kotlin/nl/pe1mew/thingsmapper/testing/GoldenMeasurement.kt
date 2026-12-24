// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.ParsedUplink
import nl.pe1mew.thingsmapper.core.Position
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionMethod
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.Rfc3339
import nl.pe1mew.thingsmapper.core.UplinkAdapter

/** The measurement of a test [message], at the position and with the arrival that `golden.py` takes. */
public fun goldenMeasurement(
    adapter: UplinkAdapter,
    message: String,
): Measurement {
    val profile =
        Profile(ProfileId("p"), "p", NetworkServerType.CHIRPSTACK_V4, "h", 1, applicationId = "a", networkName = "test")
    val arrival = checkNotNull(Rfc3339.parse("2026-12-01T10:00:01.5Z"))
    val uplink: ParsedUplink =
        when (val parsed = adapter.parse(RawMessage(null, message.encodeToByteArray(), arrival), profile)) {
            is ParseResult.Parsed -> parsed.uplink
            else -> error("no uplink: $parsed")
        }
    val position =
        Position(
            fixTime = uplink.time,
            lat = 52.123456,
            lon = 5.654321,
            source = PositionLabel.GPS,
            method = PositionMethod.INTERPOLATED,
            alt = 12.5,
            accuracyM = 4.2,
            hdop = 0.9,
            satellites = 9,
        )
    return exampleMeasurement(position = position, receptions = uplink.receptions).copy(
        networkId = uplink.networkId,
        device = uplink.device,
        time = uplink.time,
        receptionTime = uplink.receptionTime,
        fPort = uplink.fPort,
        fCnt = uplink.fCnt,
        radio = uplink.radio,
        experiment = null,
    )
}
