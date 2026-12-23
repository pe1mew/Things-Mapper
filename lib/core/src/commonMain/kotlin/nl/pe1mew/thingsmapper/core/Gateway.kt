// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.math.abs

/** Where a network server says a gateway stands; kept as delivered, also when it is not [isValid]. */
public data class GatewayLocation(
    val lat: Double,
    val lon: Double,
    val alt: Double? = null,
    val accuracyM: Double? = null,
    val source: String? = null,
) {
    /** False on null island and outside the range of degrees: no marker and no line then (REQ-F-042). */
    val isValid: Boolean
        get() = abs(lat) <= MAX_LAT && abs(lon) <= MAX_LON && !(abs(lat) < 1 && abs(lon) < 1)
}

/** An entry of the gateway registry; its key is [networkId] with [gatewayId] (FDS-5.3). */
public data class Gateway(
    val networkId: String?,
    val gatewayId: String,
    val eui: Eui?,
    val description: String?,
    val location: GatewayLocation?,
    /** The network once gave another place for it, more than 100 m away. */
    val moved: Boolean,
    val firstSeen: EpochNanos,
    val lastSeen: EpochNanos,
    val receptions: Long,
    val bestLevel: Dbm?,
) {
    /** Returns this entry after one more [reception] of the same gateway [at] a time. */
    public fun updatedBy(
        reception: Reception,
        at: EpochNanos,
    ): Gateway {
        val new = reception.location
        val old = location
        val replaces = new != null && (new.isValid || old?.isValid != true)
        return copy(
            eui = reception.gatewayEui ?: eui,
            description = reception.description ?: description,
            location = if (replaces) new else old,
            moved = moved || hasMoved(old, new),
            firstSeen = minOf(firstSeen, at),
            lastSeen = maxOf(lastSeen, at),
            receptions = receptions + 1,
            bestLevel = listOfNotNull(bestLevel, reception.level).maxOrNull(),
        )
    }

    public companion object {
        private const val MOVED_M = 100.0

        /** The entry for a gateway seen for the first time. */
        public fun of(
            reception: Reception,
            at: EpochNanos,
        ): Gateway =
            Gateway(
                networkId = reception.networkId,
                gatewayId = reception.gatewayId,
                eui = reception.gatewayEui,
                description = reception.description,
                location = reception.location,
                moved = false,
                firstSeen = at,
                lastSeen = at,
                receptions = 1,
                bestLevel = reception.level,
            )

        private fun hasMoved(
            old: GatewayLocation?,
            new: GatewayLocation?,
        ): Boolean =
            old != null && new != null && old.isValid && new.isValid &&
                distanceM(old.lat, old.lon, new.lat, new.lon) > MOVED_M
    }
}

/**
 * The member `location` of a reception; both network servers write it alike and leave out what is 0.
 * Null when it holds no coordinates.
 */
public fun JsonFields.gatewayLocation(): GatewayLocation? {
    val location = child("location")
    val lat = location.double("latitude")
    val lon = location.double("longitude")
    val isAbsent = "latitude" !in location && "longitude" !in location
    val isMalformed = (lat == null && "latitude" in location) || (lon == null && "longitude" in location)
    if (isAbsent || isMalformed) return null
    return GatewayLocation(
        lat = lat ?: 0.0,
        lon = lon ?: 0.0,
        alt = location.double("altitude"),
        accuracyM = location.double("accuracy"),
        source = location.text("source"),
    )
}
