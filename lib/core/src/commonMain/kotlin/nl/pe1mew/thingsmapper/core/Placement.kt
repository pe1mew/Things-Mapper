// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

public object DeliveryDelay {
    /** The network's clock may be ahead by this much before its time counts as unusable. */
    private val TOLERANCE = 2.seconds

    /** The time between reception and [arrival]; null without a usable [receptionTime] (FDS-4.3). */
    public fun of(
        receptionTime: EpochNanos?,
        arrival: EpochNanos,
    ): Duration? = receptionTime?.let { arrival - it }?.takeIf { it >= -TOLERANCE }

    public fun isLate(
        delay: Duration,
        liveThreshold: Duration,
    ): Boolean = delay > liveThreshold
}

/** Where a measurement belongs, and how that was found. */
public data class Placement(
    val position: Position?,
    /** From the reception time to the nearest fix used. */
    val positionAgeMs: Long? = null,
    val noPositionReason: NoPositionReason? = null,
    val deliveryDelayMs: Long? = null,
    /** Any of `LATE` and `TIME_AT_ARRIVAL`. */
    val flags: Set<MeasurementFlag> = emptySet(),
) {
    /** True until the next fix or 2 s later; nothing is uploaded before that. */
    val isProvisional: Boolean get() = position?.method == PositionMethod.PROJECTED

    public companion object {
        /**
         * Places an uplink on the [track] of the app, by the rule table of FDS-4.3.
         *
         * [track] holds the current fixes in the order of time, and [arrival] is on their time
         * scale. With [settle] the result is final: no later fix is waited for.
         */
        public fun onTrack(
            receptionTime: EpochNanos?,
            arrival: EpochNanos,
            track: List<Fix>,
            settings: PositionSettings = PositionSettings(),
            settle: Boolean = false,
        ): Placement {
            val delay = DeliveryDelay.of(receptionTime, arrival)
            if (receptionTime == null || delay == null) {
                val current = track.lastOrNull()?.takeIf { Freshness.isFresh(it, arrival, settings.freshnessWindow) }
                return Placement(
                    position = current?.toPosition(PositionMethod.ARRIVAL),
                    positionAgeMs = current?.age(arrival),
                    flags = setOf(MeasurementFlag.TIME_AT_ARRIVAL),
                )
            }
            val before = track.lastOrNull { it.time <= receptionTime }
            val after = track.firstOrNull { it.time > receptionTime }
            val nearest =
                listOfNotNull(before, after)
                    .minByOrNull { (it.time - receptionTime).absoluteValue }
                    ?.takeIf { Freshness.isFresh(it, receptionTime, settings.freshnessWindow) }
            val position =
                when {
                    before != null && after != null && after.time - before.time <= PositionAt.REACH -> {
                        PositionAt.interpolate(before, after, receptionTime)
                    }

                    nearest != null && after == null && !settle -> {
                        PositionAt.project(nearest, receptionTime)
                    }

                    else -> {
                        nearest?.toPosition(PositionMethod.NEAREST)
                    }
                }
            return Placement(
                position = position,
                positionAgeMs = nearest?.age(receptionTime),
                deliveryDelayMs = delay.inWholeMilliseconds,
                flags = lateFlag(delay, settings),
            )
        }

        /** Places an uplink where its node says it is; the app's own position is never used (FDS-4.6). */
        public fun byNode(
            uplink: ParsedUplink,
            arrival: EpochNanos,
            settings: PositionSettings = PositionSettings(),
        ): Placement {
            val delay = DeliveryDelay.of(uplink.receptionTime, arrival)
            val found = uplink.nodePosition as? NodePosition.Found
            return Placement(
                position =
                    found?.run {
                        Position(
                            fixTime = uplink.receptionTime ?: uplink.time,
                            lat = lat,
                            lon = lon,
                            source = PositionLabel.NODE,
                            method = PositionMethod.NODE,
                            alt = alt,
                            accuracyM = accuracyM,
                            hdop = hdop,
                            satellites = satellites,
                        )
                    },
                noPositionReason = (uplink.nodePosition as? NodePosition.Missing)?.reason,
                deliveryDelayMs = delay?.inWholeMilliseconds,
                flags = lateFlag(delay, settings),
            )
        }

        private fun lateFlag(
            delay: Duration?,
            settings: PositionSettings,
        ) = if (delay != null && DeliveryDelay.isLate(delay, settings.liveThreshold)) {
            setOf(MeasurementFlag.LATE)
        } else {
            emptySet()
        }

        private fun Fix.age(at: EpochNanos) = (time - at).absoluteValue.inWholeMilliseconds
    }
}
