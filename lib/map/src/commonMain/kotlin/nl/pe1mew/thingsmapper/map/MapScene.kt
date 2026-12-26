// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.LevelClass
import kotlin.time.Duration

/** How a measurement point is drawn (FDS-8.1, FDS-8.6). */
public enum class PointLook {
    LIVE,
    LATE,
    PACKET_BROKER_ONLY,
    EARLIER_SESSION,
}

private const val FIRST_CAPACITY = 1024

/**
 * What a session has on the map, in arrays of primitives (TDS-7.3). A line names its point and its gateway
 * by their number, so it moves along when its point settles.
 *
 * Not safe for several threads: one changes it, and hands a [snapshot] to whoever draws in the background.
 */
public class MapScene {
    private var data = SceneData()

    /** Number of points; a point keeps its number. */
    public val pointCount: Int get() = data.points.count

    public val lineCount: Int get() = data.lines.count

    public val gatewayCount: Int get() = data.gateways.count

    /** Number of corners of the track, its ends included. */
    public val trackCount: Int get() = data.track.count

    /** Counts the changes. */
    public var version: Int = 0
        private set

    /** Counts the steps of the track, which need no new picture: its end is drawn in every frame. */
    internal var steps = 0
        private set
    private val pen = TrackPen()

    /** The newest point that is live, which carries the ring; -1 without one. */
    internal var newest = -1
        private set

    /** Counts the points that moved after they had settled, or changed: pictures show them as they were. */
    private var corrections = 0

    /** The ids of the gateways, which stand beside their symbols. */
    internal val gatewayIds = mutableListOf<String>()

    /** Points whose place may still change, or that are on their way to it; they are drawn on every frame. */
    internal val provisional = mutableSetOf<Int>()
    internal val slides = Slides()

    public fun addPoint(
        lat: Double,
        lon: Double,
        level: LevelClass,
        look: PointLook = PointLook.LIVE,
        provisional: Boolean = false,
    ): Int {
        val i = data.points.count
        val points = data.points.plus(WebMercator.x(lon), WebMercator.y(lat), PointStyle.of(level, look))
        data = data.copy(points = points)
        if (provisional) this.provisional += i
        if (look == PointLook.LIVE || look == PointLook.PACKET_BROKER_ONLY) newest = i
        version++
        return i
    }

    /** Brings a provisional point to its final place (FDS-8.6). */
    public fun settle(
        point: Int,
        lat: Double,
        lon: Double,
    ) {
        require(point in 0..<pointCount)
        // Those of before must not wait for a map that is not on the screen
        slide()
        if (point in provisional) {
            slides.add(point, data.points, WebMercator.x(lon), WebMercator.y(lat))
        } else {
            data.points.x[point] = WebMercator.x(lon)
            data.points.y[point] = WebMercator.y(lat)
            corrections++
        }
        version++
    }

    /** Gives a point another colour and look, after a copy of its uplink brought more receptions. */
    public fun change(
        point: Int,
        level: LevelClass,
        look: PointLook,
    ) {
        require(point in 0..<pointCount)
        val style = PointStyle.of(level, look)
        if (data.points.style[point] == style) return
        data.points.style[point] = style
        corrections++
        version++
    }

    /** Moves the points that are on their way to their final place. */
    internal fun slide(scale: Float = 1f) {
        val arrived = slides.move(data.points, scale)
        if (arrived.isEmpty()) return
        provisional -= arrived
        version++
    }

    /** With its [id], which the map shows where there is room. */
    public fun addGateway(
        lat: Double,
        lon: Double,
        id: String = "",
    ): Int {
        gatewayIds += id
        val gateways = data.gateways.plus(WebMercator.x(lon), WebMercator.y(lat))
        data = data.copy(gateways = gateways)
        version++
        return gatewayCount - 1
    }

    /** The gateways of the latest uplink with the level of its reception; all others become earlier ones. */
    public fun latest(gateways: Map<Int, LevelClass>) {
        data.gateways.level.fill(EARLIER)
        gateways.forEach { (gateway, level) -> data.gateways.level[gateway] = level.ordinal.toByte() }
        version++
    }

    public fun addLine(
        point: Int,
        gateway: Int,
        level: LevelClass,
    ) {
        require(point in 0..<pointCount && gateway in 0..<gatewayCount)
        data = data.copy(lines = data.lines.plus(point, gateway, level.ordinal.toByte()))
        version++
    }

    /** The track goes on to this place; after more than [longestGap] without one a new part of it starts (FDS-8.7). */
    public fun travel(
        lat: Double,
        lon: Double,
        time: EpochNanos,
        longestGap: Duration,
    ) {
        val track = pen.move(data.track, WebMercator.x(lon), WebMercator.y(lat), time, longestGap)
        data = data.copy(track = track)
        steps++
    }

    /** For drawing at once, on the thread that changes the scene. */
    internal fun current(): SceneSnapshot = SceneSnapshot(data, provisional, version, corrections)

    internal fun snapshot(): SceneSnapshot = SceneSnapshot(data.copyOf(), provisional.toSet(), version, corrections)
}

/** Level class and look of a point in one byte. */
internal object PointStyle {
    private val levels = LevelClass.entries.size

    val count = levels * PointLook.entries.size

    fun of(
        level: LevelClass,
        look: PointLook,
    ): Byte = (look.ordinal * levels + level.ordinal).toByte()

    fun level(style: Int): LevelClass = LevelClass.entries[style % levels]

    fun look(style: Int): PointLook = PointLook.entries[style / levels]
}

/** Level of a gateway that did not receive the latest uplink. */
internal const val EARLIER: Byte = -1

internal class SceneSnapshot(
    val data: SceneData,
    val provisional: Set<Int>,
    val version: Int,
    val corrections: Int = 0,
) {
    fun isProvisional(point: Int) = provisional.isNotEmpty() && point in provisional
}

internal data class SceneData(
    val points: Points = Points(),
    val lines: Lines = Lines(),
    val gateways: Gateways = Gateways(),
    val track: Track = Track(),
) {
    fun copyOf() =
        SceneData(
            points.sized(points.count),
            lines.sized(lines.count),
            gateways.sized(gateways.count),
            track.sized(track.count),
        )
}

/** Places in world coordinates with the number of their [PointStyle]; the arrays may be longer than [count]. */
internal class Points(
    val x: DoubleArray = DoubleArray(FIRST_CAPACITY),
    val y: DoubleArray = DoubleArray(FIRST_CAPACITY),
    val style: ByteArray = ByteArray(FIRST_CAPACITY),
    val count: Int = 0,
) {
    fun sized(room: Int) = Points(x.copyOf(room), y.copyOf(room), style.copyOf(room), count)

    fun plus(
        x: Double,
        y: Double,
        style: Byte,
    ): Points {
        val to = if (count < this.x.size) this else sized(2 * count)
        to.x[count] = x
        to.y[count] = y
        to.style[count] = style
        return Points(to.x, to.y, to.style, count + 1)
    }
}

/** Numbers of the point and the gateway of each line, and the level class of its reception. */
internal class Lines(
    val point: IntArray = IntArray(FIRST_CAPACITY),
    val gateway: IntArray = IntArray(FIRST_CAPACITY),
    val level: ByteArray = ByteArray(FIRST_CAPACITY),
    val count: Int = 0,
) {
    fun sized(room: Int) = Lines(point.copyOf(room), gateway.copyOf(room), level.copyOf(room), count)

    fun plus(
        point: Int,
        gateway: Int,
        level: Byte,
    ): Lines {
        val to = if (count < this.point.size) this else sized(2 * count)
        to.point[count] = point
        to.gateway[count] = gateway
        to.level[count] = level
        return Lines(to.point, to.gateway, to.level, count + 1)
    }
}

/** Places in world coordinates with the level class of the latest uplink, or [EARLIER]. */
internal class Gateways(
    val x: DoubleArray = DoubleArray(FIRST_CAPACITY),
    val y: DoubleArray = DoubleArray(FIRST_CAPACITY),
    val level: ByteArray = ByteArray(FIRST_CAPACITY),
    val count: Int = 0,
) {
    fun sized(room: Int) = Gateways(x.copyOf(room), y.copyOf(room), level.copyOf(room), count)

    fun plus(
        x: Double,
        y: Double,
    ): Gateways {
        val to = if (count < this.x.size) this else sized(2 * count)
        to.x[count] = x
        to.y[count] = y
        to.level[count] = EARLIER
        return Gateways(to.x, to.y, to.level, count + 1)
    }
}
