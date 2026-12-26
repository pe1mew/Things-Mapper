// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.MeasurementFlag
import nl.pe1mew.thingsmapper.core.MeasurementId
import nl.pe1mew.thingsmapper.core.PositionMethod
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.SessionRoute
import nl.pe1mew.thingsmapper.map.MapScene
import nl.pe1mew.thingsmapper.map.PointLook
import kotlin.time.Duration

/** What the map screen tells of a session besides its points. */
@Immutable
internal data class SessionFigures(
    /** In metres. */
    val distance: Double = 0.0,
    val gateways: Int = 0,
    val best: Dbm? = null,
    val worst: Dbm? = null,
)

/**
 * The measurements of one session on the map, in whatever order they come (FDS-8.1, FDS-8.6). It can be made again
 * out of the store at any time, so it is not kept anywhere.
 */
internal class SessionOnMap(
    /** After so long without a position nobody knows which way the user went. */
    private val longestGap: Duration,
) {
    val scene = MapScene()

    private val route = SessionRoute()
    private val gateways = mutableMapOf<Pair<String?, String>, Int?>()
    private var best: Dbm? = null
    private var worst: Dbm? = null

    /** Of the last stored fixes, which may come once more as events. */
    private val drawnFixes = mutableSetOf<EpochNanos>()

    /** Those that may still change. */
    private val recent = LinkedHashMap<MeasurementId, Drawn>()
    private var latest: MeasurementId? = null

    val figures: SessionFigures get() = SessionFigures(route.length, gateways.size, best, worst)

    private class Drawn(
        var measurement: Measurement,
        /** Its number in the scene; null without a place. */
        var point: Int? = null,
    ) {
        /** The gateways to which it has a line. */
        val lines = mutableSetOf<Int>()
    }

    /** A new measurement; nothing when it is there already, because it was in the store as well. */
    fun add(measurement: Measurement) {
        if (measurement.id in recent) return
        val drawn = Drawn(measurement)
        recent[measurement.id] = drawn
        if (recent.size > MOST_RECENT) recent.remove(recent.keys.first())
        if (MeasurementFlag.LATE !in measurement.flags) latest = measurement.id
        draw(drawn)
    }

    /** The place of a measurement is final now, or a copy of its uplink brought more receptions. */
    fun change(measurement: Measurement) {
        val drawn = recent[measurement.id] ?: return
        route.remove(drawn.measurement)
        val before = drawn.measurement
        drawn.measurement = measurement
        drawn.point?.let { point ->
            scene.change(point, LevelClass.of(measurement.bestLevel), measurement.look)
            val place = measurement.position
            // How it was found is part of a position: a final one differs from a provisional one at the same place
            if (place != null && place != before.position) scene.settle(point, place.lat, place.lon)
        }
        draw(drawn)
    }

    /** The track that is stored already; before anything else of it comes. */
    fun travelled(stored: List<Fix>) {
        stored.forEach(::draw)
        stored.takeLast(MOST_TWICE).mapTo(drawnFixes) { it.time }
    }

    /** The track goes on; nothing when the fix was in the store as well. */
    fun travel(fix: Fix) {
        if (!drawnFixes.remove(fix.time)) draw(fix)
    }

    private fun draw(fix: Fix) = scene.travel(fix.lat, fix.lon, fix.time, longestGap)

    private fun draw(drawn: Drawn) {
        val measurement = drawn.measurement
        val level = measurement.bestLevel
        if (drawn.point == null) {
            drawn.point =
                measurement.position?.let {
                    val isProvisional = measurement.isProvisional
                    scene.addPoint(it.lat, it.lon, LevelClass.of(level), measurement.look, isProvisional)
                }
        }
        route.add(measurement)
        if (level != null) {
            best = maxOf(best ?: level, level)
            worst = minOf(worst ?: level, level)
        }
        drawReceptions(drawn)
    }

    /** A gateway with two antennas gets one line, with the better level. */
    private fun drawReceptions(drawn: Drawn) {
        val heard = mutableMapOf<Int, LevelClass>()
        for ((key, receptions) in drawn.measurement.receptions.groupBy { it.networkId to it.gatewayId }) {
            val number = gateways[key] ?: scene.gatewayOf(receptions).also { gateways[key] = it } ?: continue
            val level = LevelClass.of(receptions.mapNotNull { it.level }.maxOrNull())
            heard[number] = level
            drawn.point?.let { if (drawn.lines.add(number)) scene.addLine(it, number, level) }
        }
        if (drawn.measurement.id == latest) scene.latest(heard)
    }

    /** Null as long as nobody has said where it stands. */
    private fun MapScene.gatewayOf(receptions: List<Reception>): Int? =
        receptions.firstOrNull { it.location?.isValid == true }?.let { reception ->
            reception.location?.let { addGateway(it.lat, it.lon, reception.gatewayId) }
        }

    private companion object {
        /** More than can wait for their final place. */
        const val MOST_RECENT = 1000

        /** More fixes than can come while the store is read. */
        const val MOST_TWICE = 1000
    }
}

private val Measurement.isProvisional get() = position?.method == PositionMethod.PROJECTED

private val Measurement.look
    get() =
        when {
            MeasurementFlag.LATE in flags -> PointLook.LATE
            pbOnly -> PointLook.PACKET_BROKER_ONLY
            else -> PointLook.LIVE
        }
