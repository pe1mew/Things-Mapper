// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.VirtualClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ManualSourceTest {
    private val place = FixedPosition(52.0861, 5.1187, alt = 4.0)

    @Test
    fun theSamePositionWhileItRuns() =
        runTest {
            val clock = VirtualClock(testScheduler)
            val source = ManualSource(place, clock)
            val fixes = mutableListOf<Fix>()
            backgroundScope.launch { source.fixes.toList(fixes) }
            advanceTimeBy(10.seconds)
            assertEquals(emptyList(), fixes)
            val started = clock.now()
            source.start()
            advanceTimeBy(9.seconds)
            source.stop()
            advanceTimeBy(10.seconds)
            val expected = Fix(started, place.lat, place.lon, PositionLabel.MANUAL, place.alt)
            assertEquals(listOf(0, 4, 8).map { expected.copy(time = started + it.seconds) }, fixes)
        }

    /** Also with the shortest window it never expires. */
    @Test
    fun itStaysTheCurrentPosition() =
        runTest {
            val source = ManualSource(place, VirtualClock(testScheduler))
            val position =
                CurrentPosition(listOf(source), VirtualClock(testScheduler), backgroundScope) {
                    PositionSettings(freshnessWindow = 5.seconds)
                }
            backgroundScope.launch { position.fixes.collect {} }
            runCurrent()
            repeat(30) {
                advanceTimeBy(1.seconds)
                assertIs<PositionState.Current>(position.state.value)
            }
        }

    @Test
    fun onlyAPlaceOnEarth() {
        assertFailsWith<IllegalArgumentException> { FixedPosition(90.1, 0.0) }
        assertFailsWith<IllegalArgumentException> { FixedPosition(0.0, -180.1) }
        assertFailsWith<IllegalArgumentException> { FixedPosition(Double.NaN, 0.0) }
    }
}
