// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Duration.Companion.seconds

/** A position that the user has entered, with the height above mean sea level when known (FDS-4.1). */
public data class FixedPosition(
    val lat: Double,
    val lon: Double,
    val alt: Double? = null,
) {
    init {
        require(isValid(lat, lon)) { "$lat, $lon is no position" }
    }

    public companion object {
        private const val MAX_LAT = 90.0
        private const val MAX_LON = 180.0

        public fun isValid(
            lat: Double,
            lon: Double,
        ): Boolean = lat in -MAX_LAT..MAX_LAT && lon in -MAX_LON..MAX_LON
    }
}

/** For a fixed installation, or a place without reception. */
public class ManualSource(
    private val position: FixedPosition,
    private val clock: Clock,
) : PositionSource {
    private val mutableStatus = MutableStateFlow<SourceStatus>(SourceStatus.Stopped)

    override val status: StateFlow<SourceStatus> = mutableStatus.asStateFlow()

    override val fixes: Flow<Fix> =
        channelFlow {
            status.collectLatest {
                while (it == SourceStatus.Running) {
                    send(Fix(clock.now(), position.lat, position.lon, PositionLabel.MANUAL, position.alt))
                    delay(REPEAT)
                }
            }
        }

    override suspend fun start() {
        mutableStatus.value = SourceStatus.Running
    }

    override suspend fun stop() {
        mutableStatus.value = SourceStatus.Stopped
    }

    private companion object {
        /** Often enough for the shortest freshness window, 5 s, and no more: every fix is a row in the track. */
        val REPEAT = 4.seconds
    }
}
