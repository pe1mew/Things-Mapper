// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/** Gives uplinks their place, and settles the provisional ones (FDS-4.3, FDS-4.6). Only the pipeline uses it. */
internal class GeoTagger(
    private val track: TrackStore,
    private val clock: Clock,
    private val settings: () -> PositionSettings,
) {
    /** A measurement whose position is still provisional. */
    class Waiting(
        val measurement: Measurement,
        val from: ActiveBinding,
        val arrival: EpochNanos,
        val until: Long,
    )

    private val waiting = LinkedHashMap<MeasurementId, Waiting>()

    suspend fun place(
        uplink: ParsedUplink,
        mode: PositionMode,
        arrival: EpochNanos,
    ): Placement {
        val settings = settings()
        if (mode == PositionMode.NODE) return Placement.byNode(uplink, arrival, settings)
        val section = track.around(uplink.receptionTime, settings.freshnessWindow)
        return Placement.onTrack(uplink.receptionTime, arrival, section.fixes, settings, settle = section.isPast)
    }

    fun await(
        measurement: Measurement,
        from: ActiveBinding,
        arrival: EpochNanos,
    ) {
        val until = clock.monotonicNanos() + LONGEST.inWholeNanoseconds
        waiting[measurement.id] = Waiting(measurement, from, arrival, until)
    }

    /** After a merge, so that the settled measurement keeps what was added to it. */
    fun replace(measurement: Measurement) {
        waiting[measurement.id]?.let {
            waiting[measurement.id] = Waiting(measurement, it.from, it.arrival, it.until)
        }
    }

    fun done(measurement: Measurement) {
        waiting.remove(measurement.id)
    }

    /** The time until the first one settles without another fix; null when none waits. */
    fun untilNext(): Duration? =
        waiting.values
            .firstOrNull()
            ?.let { (it.until - clock.monotonicNanos()).nanoseconds.coerceAtLeast(Duration.ZERO) }

    /** Those with a fix after their reception time, and those that have waited long enough. */
    fun due(): List<Waiting> {
        val newest = track.recent.lastOrNull()?.time
        val now = clock.monotonicNanos()
        return waiting.values.filter { waits ->
            val received = waits.measurement.receptionTime
            now >= waits.until || (newest != null && received != null && newest > received)
        }
    }

    fun all(): List<Waiting> = waiting.values.toList()

    /** The measurement with its final position, by the fixes at hand. */
    suspend fun settled(waits: Waiting): Measurement {
        val settings = settings()
        val received = waits.measurement.receptionTime
        val fixes = track.around(received, settings.freshnessWindow).fixes
        return waits.measurement.settledBy(Placement.onTrack(received, waits.arrival, fixes, settings, settle = true))
    }

    private companion object {
        val LONGEST = 2.seconds
    }
}
