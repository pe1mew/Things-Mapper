// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.GatewayLocation
import nl.pe1mew.thingsmapper.core.LevelClass
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.MeasurementFlag
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionMethod
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.map.Camera
import nl.pe1mew.thingsmapper.map.MapLayers
import nl.pe1mew.thingsmapper.map.MapState
import nl.pe1mew.thingsmapper.map.MapView
import nl.pe1mew.thingsmapper.map.Viewport
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.examplePosition
import nl.pe1mew.thingsmapper.testing.exampleReception
import nl.pe1mew.thingsmapper.testing.exampleTime
import org.jetbrains.skia.Bitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** FDS-8.1 and FDS-8.6, on what the map really draws. */
class SessionOnMapTest {
    private val session = SessionOnMap(15.seconds)
    private val scene get() = session.scene

    private fun heard(
        gateway: String,
        rssi: Double,
        lat: Double? = 52.01,
        lon: Double = 5.0,
    ): Reception =
        exampleReception(gateway).copy(
            rssi = Dbm(rssi),
            snr = Db(5.0),
            location = lat?.let { GatewayLocation(it, lon) },
        )

    private fun uplink(
        id: String,
        vararg receptions: Reception,
        method: PositionMethod? = PositionMethod.INTERPOLATED,
        lat: Double = 52.0,
        flags: Set<MeasurementFlag> = emptySet(),
    ): Measurement =
        exampleMeasurement(id, receptions = receptions.toList(), position = null).copy(
            // The number in the id is the minute
            position =
                method?.let {
                    examplePosition(it).copy(fixTime = exampleTime(id.last().code * 60), lat = lat, lon = 5.0)
                },
            flags = flags,
            pbOnly = false,
        )

    /** The surroundings of a place on the map, when all points have arrived. */
    private fun around(lat: Double): List<Int> {
        val state = MapState(scene, Camera.at(lat, 5.0, 15.0, Viewport(SIDE, SIDE)))
        state.layers = MapLayers(lines = false)
        val window =
            ImageComposeScene(SIDE, SIDE, Density(1f)) { MapView(state, { null }, Modifier.fillMaxSize()) }
        val image = Bitmap.makeFromImage((0..60).map { window.render(it * 50_000_000L) }.last())
        window.close()
        return List(SIDE * SIDE) { image.getColor(it % SIDE, it / SIDE) }
    }

    private fun colourAt(lat: Double) = around(lat)[SIDE * SIDE / 2 + SIDE / 2]

    private val LevelClass.argb get() = rgb or (0xFF shl 24)

    @Test
    fun aMeasurementIsAPointWithALineToEachGateway() {
        session.add(uplink("m-1", heard("gw-1", -97.0), heard("gw-2", -112.0, 52.02), heard("gw-3", -90.0, null)))
        assertEquals(listOf(1, 2, 2), listOf(scene.pointCount, scene.lineCount, scene.gatewayCount))
        assertEquals(LevelClass.RED.argb, colourAt(52.0), "the best level")
        assertEquals(LevelClass.RED.argb, colourAt(52.01))
        assertEquals(LevelClass.GREEN.argb, colourAt(52.02))
        with(session.figures) {
            assertEquals(3, gateways, "also one without a place")
            assertEquals(Dbm(-90.0) to Dbm(-90.0), best to worst)
        }
        // The same again, from the store and as an event
        session.add(uplink("m-1", heard("gw-1", -97.0)))
        assertEquals(1, scene.pointCount)
        session.add(uplink("m-2", heard("gw-2", -103.0, 52.02), lat = 52.03))
        assertEquals(listOf(2, 3, 2), listOf(scene.pointCount, scene.lineCount, scene.gatewayCount))
        assertEquals(LevelClass.ORANGE.argb, colourAt(52.02))
        assertNotEquals(LevelClass.RED.argb, colourAt(52.01), "it did not receive the latest one")
        assertEquals(Dbm(-90.0) to Dbm(-103.0), session.figures.best to session.figures.worst)
        assertTrue(session.figures.distance > 3000)
    }

    private fun fix(second: Int) =
        Fix(exampleTime(second), 52.0 + second * 0.0001, 5.0, PositionLabel.GPS, accuracyM = 4.0)

    /** FDS-8.7: a fix may come from the store and as an event. */
    @Test
    fun theTrackGoesOnWhereTheStoreEnds() {
        session.travelled((0..20).map(::fix))
        val stored = scene.trackCount
        assertEquals(2, stored)
        // Those that came while the store was read
        (15..20).forEach { session.travel(fix(it)) }
        assertEquals(stored, scene.trackCount, "not back to an earlier place")
        (21..40).forEach { session.travel(fix(it)) }
        assertEquals(stored, scene.trackCount, "straight on")
        session.travel(fix(56))
        session.travel(fix(57))
        assertEquals(stored + 2, scene.trackCount, "nobody knows the way in between")
        assertEquals(0, scene.pointCount)
    }

    @Test
    fun twoAntennasAreOneGateway() {
        session.add(uplink("m-1", heard("gw-1", -118.0), heard("gw-1", -103.0).copy(antennaIndex = 2)))
        assertEquals(listOf(1, 1), listOf(scene.lineCount, scene.gatewayCount))
        assertEquals(LevelClass.ORANGE.argb, colourAt(52.01))
        val other = heard("gw-1", -103.0, 52.02).copy(networkId = "another")
        session.add(uplink("m-2", other))
        assertEquals(2, scene.gatewayCount, "the same name in another network")
    }

    @Test
    fun aGatewayAppearsOnceItsPlaceIsKnown() {
        session.add(uplink("m-1", heard("gw-1", -97.0, null), heard("gw-2", -97.0, 0.0, 0.0)))
        assertEquals(listOf(1, 0, 0), listOf(scene.pointCount, scene.lineCount, scene.gatewayCount))
        session.add(uplink("m-2", heard("gw-1", -97.0)))
        assertEquals(listOf(2, 1, 1), listOf(scene.pointCount, scene.lineCount, scene.gatewayCount))
        assertEquals(2, session.figures.gateways)
    }

    /** Provisional at first, and at its place when the next fix is there. */
    @Test
    fun aPointSettles() {
        val first = uplink("m-1", heard("gw-1", -112.0), method = PositionMethod.PROJECTED)
        session.add(first)
        val provisional = colourAt(52.0)
        session.change(uplink("m-1", heard("gw-1", -112.0), lat = 52.005))
        Thread.sleep(SLIDE_MS)
        assertEquals(1 to 1, scene.pointCount to scene.lineCount)
        assertEquals(LevelClass.GREEN.argb, colourAt(52.005))
        assertNotEquals(LevelClass.GREEN.argb, colourAt(52.0))
        assertNotEquals(LevelClass.GREEN.argb, provisional)
        assertEquals(0.0, session.figures.distance)
    }

    @Test
    fun aPointThatWasRightSettlesWhereItIs() {
        session.add(uplink("m-1", heard("gw-1", -112.0), method = PositionMethod.PROJECTED))
        session.change(uplink("m-1", heard("gw-1", -112.0)))
        Thread.sleep(SLIDE_MS)
        assertEquals(LevelClass.GREEN.argb, colourAt(52.0))
    }

    @Test
    fun aCopyBringsMoreReceptions() {
        session.add(uplink("m-1", heard("gw-1", -118.0)))
        session.change(uplink("m-1", heard("gw-1", -118.0), heard("gw-2", -97.0, 52.02)))
        assertEquals(listOf(1, 2, 2), listOf(scene.pointCount, scene.lineCount, scene.gatewayCount))
        assertEquals(LevelClass.RED.argb, colourAt(52.0))
        assertEquals(LevelClass.RED.argb, colourAt(52.02))
        session.change(uplink("m-unknown", heard("gw-3", -97.0, 52.03)))
        assertEquals(1, scene.pointCount)
    }

    /** Without a position there is no point, until one is found; the gateways show all the same. */
    @Test
    fun aMeasurementWithoutAPlace() {
        session.add(uplink("m-1", heard("gw-1", -97.0), method = null))
        assertEquals(listOf(0, 0, 1), listOf(scene.pointCount, scene.lineCount, scene.gatewayCount))
        assertEquals(LevelClass.RED.argb, colourAt(52.01))
        session.change(uplink("m-1", heard("gw-1", -97.0)))
        assertEquals(1 to 1, scene.pointCount to scene.lineCount)
    }

    @Test
    fun aPointOfPacketBrokerOnlyLooksDifferent() {
        val receptions = arrayOf(heard("gw-1", -112.0))
        session.add(uplink("m-1", *receptions).copy(pbOnly = true))
        val foreign = around(52.0)
        // A copy that came straight from a gateway of the own network
        session.change(uplink("m-1", *receptions))
        assertNotEquals(around(52.0), foreign, "it looks different")
    }

    @Test
    fun aLateUplinkIsNotTheLatest() {
        session.add(uplink("m-1", heard("gw-1", -97.0)))
        session.add(uplink("m-0", heard("gw-2", -112.0, 52.02), lat = 52.03, flags = setOf(MeasurementFlag.LATE)))
        assertEquals(LevelClass.RED.argb, colourAt(52.01))
        assertNotEquals(LevelClass.GREEN.argb, colourAt(52.02))
        val late = around(52.03)
        session.add(uplink("m-3", heard("gw-2", -112.0, 52.02), lat = 52.05))
        assertNotEquals(around(52.05), late, "it looks different")
        assertEquals(3, scene.pointCount)
    }

    private companion object {
        const val SIDE = 100

        /** A little longer than a point takes to its place. */
        const val SLIDE_MS = 300L
    }
}
