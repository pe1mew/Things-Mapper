// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration.Companion.seconds

/**
 * How far a session went, from the places of its measurements in whatever order they come (FDS-9.2). The nodes that
 * take the position of the app travel together; a node that sends its own goes its own way, and the longest way counts.
 */
public class SessionRoute {
    private val ways = mutableMapOf<String?, Way>()

    /** In metres. */
    public val length: Double get() = ways.values.maxOfOrNull { it.length } ?: 0.0

    public fun add(measurement: Measurement) {
        val position = measurement.position ?: return
        ways.getOrPut(measurement.traveller(position)) { Way() }.add(position)
    }

    /** Takes back what [add] did, before the measurement comes again with another place. */
    public fun remove(measurement: Measurement) {
        val position = measurement.position ?: return
        ways[measurement.traveller(position)]?.remove(position)
    }

    private fun Measurement.traveller(position: Position): String? =
        if (position.method == PositionMethod.NODE) device.devId ?: device.devEui?.toString() ?: "" else null

    private class Stop(
        val time: EpochNanos,
        val lat: Double,
        val lon: Double,
    ) {
        /** The distance to [next]; none after a jump, which no vehicle makes. */
        fun to(next: Stop): Double {
            val metres = distanceM(lat, lon, next.lat, next.lon)
            val isJump = metres > JUMP_M && (next.time - time).absoluteValue <= JUMP_TIME
            return if (isJump) 0.0 else metres
        }
    }

    /** The places in the order of time. */
    private class Way {
        private val stops = mutableListOf<Stop>()
        var length = 0.0
            private set

        fun add(position: Position) {
            val stop = Stop(position.fixTime, position.lat, position.lon)
            // Most are the newest
            val index = stops.indexOfLast { it.time <= stop.time } + 1
            length += around(index - 1, index, stop)
            stops.add(index, stop)
        }

        fun remove(position: Position) {
            val index =
                stops.indexOfLast {
                    it.time == position.fixTime && it.lat == position.lat && it.lon == position.lon
                }
            if (index < 0) return
            val stop = stops.removeAt(index)
            length -= around(index - 1, index, stop)
        }

        /** What a [stop] between two others adds to the way. */
        private fun around(
            before: Int,
            after: Int,
            stop: Stop,
        ): Double {
            val from = stops.getOrNull(before)
            val to = stops.getOrNull(after)
            val direct = if (from != null && to != null) from.to(to) else 0.0
            return (from?.to(stop) ?: 0.0) + (to?.let(stop::to) ?: 0.0) - direct
        }
    }

    private companion object {
        const val JUMP_M = 1000.0
        val JUMP_TIME = 1.seconds
    }
}
