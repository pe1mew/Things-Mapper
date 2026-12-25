// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import nl.pe1mew.thingsmapper.core.LevelClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapSceneTest {
    @Test
    fun keepsWhatWasAddedWhileItGrows() {
        val scene = MapScene()
        val gateways = List(1500) { scene.addGateway(50.0 + it / 1000.0, 5.0) }
        repeat(5000) { i ->
            val point = scene.addPoint(52.0, i / 100.0, LevelClass.entries[i % 7], PointLook.entries[i % 4])
            scene.addLine(point, gateways[i % 1500], LevelClass.GREEN)
        }
        val data = scene.snapshot().data
        assertEquals(listOf(5000, 5000, 1500), listOf(scene.pointCount, scene.lineCount, scene.gatewayCount))
        assertEquals(WebMercator.x(49.99), data.points.x[4999])
        assertEquals(4999 % 1500, data.lines.gateway[4999])
        assertEquals(LevelClass.entries[4999 % 7], PointStyle.level(data.points.style[4999].toInt()))
        assertEquals(PointLook.entries[4999 % 4], PointStyle.look(data.points.style[4999].toInt()))
        assertTrue(data.gateways.level.all { it == EARLIER })
    }

    @Test
    fun aSnapshotDoesNotChange() {
        val scene = MapScene()
        val point = scene.addPoint(52.0, 5.0, LevelClass.RED, provisional = true)
        val before = scene.snapshot()
        scene.settle(point, 52.1, 5.1)
        scene.slide(scale = 0f)
        scene.addPoint(52.2, 5.2, LevelClass.RED)
        assertEquals(1, before.data.points.count)
        assertEquals(WebMercator.x(5.0), before.data.points.x[0])
        assertTrue(before.isProvisional(0))
        assertFalse(scene.snapshot().isProvisional(0))
        assertEquals(
            WebMercator.x(5.1),
            scene
                .snapshot()
                .data.points.x[0],
        )
    }

    /** TC-MA-15: late points and those of earlier sessions never take the ring. */
    @Test
    fun theNewestLivePointHasTheRing() {
        val scene = MapScene()
        assertEquals(-1, scene.newest)
        scene.addPoint(52.0, 5.0, LevelClass.RED)
        val newest = scene.addPoint(52.0, 5.0, LevelClass.RED, PointLook.PACKET_BROKER_ONLY)
        scene.addPoint(52.0, 5.0, LevelClass.RED, PointLook.LATE)
        scene.addPoint(52.0, 5.0, LevelClass.RED, PointLook.EARLIER_SESSION)
        assertEquals(newest, scene.newest)
    }

    @Test
    fun onlyTheGatewaysOfTheLatestUplinkHaveItsLevel() {
        val scene = MapScene()
        repeat(3) { scene.addGateway(52.0, 5.0) }
        scene.latest(mapOf(0 to LevelClass.RED, 1 to LevelClass.BLUE))
        scene.latest(mapOf(1 to LevelClass.GREEN))
        val green = LevelClass.GREEN.ordinal.toByte()
        assertEquals(
            listOf(EARLIER, green, EARLIER),
            scene
                .snapshot()
                .data.gateways.level
                .toList(),
        )
    }

    /** A copy of an uplink can bring a better level; the pictures of before show the old one. */
    @Test
    fun aPointChangesItsLook() {
        val scene = MapScene()
        val point = scene.addPoint(52.0, 5.0, LevelClass.BLUE, PointLook.PACKET_BROKER_ONLY)
        val before = scene.snapshot()
        scene.change(point, LevelClass.BLUE, PointLook.PACKET_BROKER_ONLY)
        assertEquals(before.version, scene.version)
        scene.change(point, LevelClass.RED, PointLook.LIVE)
        val after = scene.snapshot()
        assertEquals(PointStyle.of(LevelClass.RED, PointLook.LIVE), after.data.points.style[0])
        assertTrue(after.version > before.version && after.corrections > before.corrections)
    }
}
