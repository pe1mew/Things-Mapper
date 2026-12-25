// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.examplePosition
import nl.pe1mew.thingsmapper.testing.exampleTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** TC-IS-04: the length of the route, FDS-9.2. */
class SessionRouteTest {
    private val route = SessionRoute()

    /** One thousandth of a degree of latitude, on the sphere of [distanceM]. */
    private val step = distanceM(52.0, 5.0, 52.001, 5.0)

    /** At [north] thousandths of a degree. */
    private fun at(
        seconds: Int,
        north: Int,
        method: PositionMethod = PositionMethod.INTERPOLATED,
        node: String = "node-1",
    ): Measurement {
        val position =
            examplePosition(method).copy(fixTime = exampleTime(seconds), lat = 52.0 + north / 1000.0, lon = 5.0)
        return exampleMeasurement("m-$node-$seconds", seconds = seconds, position = position)
            .copy(device = DeviceIds("app", node, null))
    }

    private fun assertSteps(steps: Int) = assertEquals(steps * step, route.length, absoluteTolerance = 0.01)

    @Test
    fun addsUpTheWayInTheOrderOfTime() {
        assertEquals(0.0, route.length)
        route.add(at(10, 0))
        assertSteps(0)
        route.add(at(30, 2))
        route.add(at(40, 1))
        assertSteps(3)
        // A late uplink from between the first two, from a detour
        route.add(at(20, 4))
        assertSteps(4 + 2 + 1)
        route.add(at(0, 0).copy(position = null))
        assertSteps(7)
    }

    @Test
    fun aPlaceThatSettlesCountsOnce() {
        route.add(at(10, 0))
        val first = at(20, 5, PositionMethod.PROJECTED)
        route.add(first)
        route.add(at(30, 3))
        assertSteps(7)
        route.remove(first)
        assertSteps(3)
        route.add(at(20, 2))
        assertSteps(3)
        route.remove(at(99, 99))
        assertSteps(3)
    }

    @Test
    fun nodesWithTheirOwnPositionAreNotOneTraveller() {
        // Both on the table of the car: one way
        route.add(at(10, 0, node = "a"))
        route.add(at(20, 1, node = "b"))
        route.add(at(30, 2, node = "a"))
        assertSteps(2)
        route.add(at(10, 100, PositionMethod.NODE, "c"))
        route.add(at(20, 200, PositionMethod.NODE, "d"))
        assertSteps(2)
        route.add(at(30, 105, PositionMethod.NODE, "c"))
        assertSteps(5)
    }

    @Test
    fun aJumpIsNoDistance() {
        route.add(at(10, 0))
        route.add(at(11, 20))
        assertSteps(0)
        route.add(at(31, 40))
        assertSteps(20)
    }
}
