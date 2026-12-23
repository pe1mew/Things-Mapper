// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration

public object Freshness {
    /** True when [fix] lies within the [window] of [at], before or after it (REQ-F-031). */
    public fun isFresh(
        fix: Fix,
        at: EpochNanos,
        window: Duration,
    ): Boolean = (fix.time - at).absoluteValue <= window
}

/** Chooses the current fix (FDS-4.2, REQ-F-033). */
public object FixSelector {
    private const val COARSER = 3.0

    /**
     * Returns the newest of the [candidates] that is not much coarser than the best one
     * within the [window] before [now], or null when none of them is fresh.
     *
     * So the ordinary variation from fix to fix never holds the position back, and a coarse
     * fix waits until the better one has expired. A fix without accuracy, such as one entered
     * by hand, cannot be compared and is never coarse. Of fixes with the same time the source
     * decides, then the accuracy.
     */
    public fun choose(
        candidates: Collection<Fix>,
        now: EpochNanos,
        window: Duration,
    ): Fix? {
        val fresh = candidates.filter { it.time <= now && Freshness.isFresh(it, now, window) }
        val best = fresh.mapNotNull { it.accuracyM }.minOrNull() ?: Double.MAX_VALUE
        return fresh
            .filter { (it.accuracyM ?: 0.0) <= best * COARSER }
            .maxWithOrNull(
                compareBy<Fix> { it.time }
                    .thenBy { it.source.priority }
                    .thenByDescending { it.accuracyM ?: Double.MAX_VALUE },
            )
    }
}
