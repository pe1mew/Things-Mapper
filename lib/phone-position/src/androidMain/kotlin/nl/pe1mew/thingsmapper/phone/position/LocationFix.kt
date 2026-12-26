// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.phone.position

import android.location.Location
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.PositionLabel

/** At the time of the satellites, with only what the receiver has told. */
public fun Location.toFix(
    source: PositionLabel,
    height: Double?,
    satellites: Int? = null,
): Fix =
    Fix(
        time = EpochNanos(time * NANOS_PER_MS),
        lat = latitude,
        lon = longitude,
        source = source,
        alt = height,
        accuracyM = if (hasAccuracy()) accuracy.toDouble() else null,
        satellites = satellites,
        speed = if (hasSpeed()) speed.toDouble() else null,
        bearing = if (hasBearing()) bearing.toDouble() else null,
    )

private const val NANOS_PER_MS = 1_000_000L
