// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Where a position comes from; exports and uploads carry the [label] (REQ-F-032). */
public enum class PositionLabel(
    public val label: String,
    internal val priority: Int,
) {
    GPS("gps", priority = 3),
    NMEA("nmea", priority = 3),
    CAR("car", priority = 3),
    FUSED("fused", priority = 2),
    NETWORK("network", priority = 1),
    MANUAL("manual", priority = 0),

    /** Sent by the node itself (FDS-4.6); never a fix of the app. */
    NODE("node", priority = 0),
}

/** One position of the app's own source at [time]; the session track consists of these (FDS-4.5). */
public data class Fix(
    val time: EpochNanos,
    val lat: Double,
    val lon: Double,
    val source: PositionLabel,
    val alt: Double? = null,
    val accuracyM: Double? = null,
    val hdop: Double? = null,
    val satellites: Int? = null,
    /** In m/s. */
    val speed: Double? = null,
    /** In degrees, clockwise from north. */
    val bearing: Double? = null,
)

public enum class PositionMethod {
    INTERPOLATED,
    NEAREST,

    /** Provisional: replaced when the next fix arrives, or after 2 s. */
    PROJECTED,

    /** At the arrival of the message, because it has no usable reception time. */
    ARRIVAL,

    /** From the decoded payload of the node. */
    NODE,
}

/** The position of a measurement; [fixTime] is the time it applies to. */
public data class Position(
    val fixTime: EpochNanos,
    val lat: Double,
    val lon: Double,
    val source: PositionLabel,
    val method: PositionMethod,
    val alt: Double? = null,
    val accuracyM: Double? = null,
    val hdop: Double? = null,
    val satellites: Int? = null,
    val speed: Double? = null,
    val bearing: Double? = null,
)

/** What the decoded payload of a node says about its position (FDS §3.2.3). */
public sealed interface NodePosition {
    public data class Found(
        val lat: Double,
        val lon: Double,
        val alt: Double? = null,
        val accuracyM: Double? = null,
        val hdop: Double? = null,
        val satellites: Int? = null,
    ) : NodePosition

    public data class Missing(
        val reason: NoPositionReason,
    ) : NodePosition
}

/** Why a message of a node with GPS has no position (FDS-4.6). */
public enum class NoPositionReason {
    NOT_DECODED,
    NO_FIELDS,
    NO_FIX,
}

/** The settings of FDS-4.3. */
public data class PositionSettings(
    /** A fix further than this from the reception time does not count (REQ-F-031). */
    val freshnessWindow: Duration = 10.seconds,
    /** A measurement delivered later than this is *late* (REQ-F-181). */
    val liveThreshold: Duration = 10.seconds,
) {
    init {
        require(freshnessWindow in FRESHNESS_WINDOW) { "freshness window $freshnessWindow is not 5 to 30 s" }
        require(liveThreshold in LIVE_THRESHOLD) { "live threshold $liveThreshold is not 5 to 60 s" }
    }

    public companion object {
        /** What the settings allow (FDS-12.2). */
        public val FRESHNESS_WINDOW: ClosedRange<Duration> = 5.seconds..30.seconds
        public val LIVE_THRESHOLD: ClosedRange<Duration> = 5.seconds..60.seconds
    }
}
