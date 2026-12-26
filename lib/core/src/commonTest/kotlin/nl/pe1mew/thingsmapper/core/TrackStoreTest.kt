// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.MemoryStorage
import nl.pe1mew.thingsmapper.testing.TestClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** FDS-4.5. */
class TrackStoreTest {
    private val stores = MemoryStorage(TestClock()).stores
    private val heard = mutableListOf<Fix>()
    private val track = TrackStore(session().id, stores.fixes, heard::add)

    private fun times() = track.recent.map { (it.time - start).inWholeMilliseconds / 1000.0 }

    @Test
    fun oneFixInASecond() {
        // A receiver that sends every second, a little early or late: all of them
        val everySecond = listOf(0.0, 1.05, 1.96, 3.0, 3.95, 5.02)
        everySecond.forEach { track.add(fix(it)) }
        assertEquals(everySecond, times())
        // Ten in a second: one of them
        repeat(200) { track.add(fix(10 + it / 10.0)) }
        assertTrue(track.recent.count { it.time >= at(10) } in 20..21)
        assertEquals(track.recent, heard, "the map hears of the same ones")
    }

    @Test
    fun anEarlierFixReplacesWhatCameAfterIt() {
        listOf(0.0, 1.0, 2.0, 500.0).forEach { track.add(fix(it)) }
        track.add(fix(3.0))
        track.add(fix(3.0, accuracyM = 2.0))
        assertEquals(listOf(0.0, 1.0, 2.0, 3.0), times())
        assertEquals(2.0, track.recent.last().accuracyM)
    }

    @Test
    fun theMobileNetworkPlacesNothingWhenItIsCoarse() {
        track.add(fix(0.0, accuracyM = 51.0, source = PositionLabel.NETWORK))
        track.add(fix(1.0, accuracyM = null, source = PositionLabel.NETWORK))
        track.add(fix(2.0, accuracyM = 50.0, source = PositionLabel.NETWORK))
        track.add(fix(3.0, accuracyM = 51.0))
        assertEquals(listOf(2.0, 3.0), times())
    }

    @Test
    fun whatLeftTheMemoryComesFromTheStore() =
        runTest {
            stores.sessions.start(session())
            repeat(901) { track.add(fix(it.toDouble())) }
            assertEquals(601, track.recent.size)
            track.close()
            track.save()
            val late = track.around(at(100), window)
            assertEquals((90..110).map { at(it) }, late.fixes.map { it.time })
            assertTrue(late.isPast)
            assertFalse(track.around(at(310), window).isPast)
            assertTrue(track.around(at(309), window).isPast)
            assertEquals(track.recent, track.around(null, window).fixes)
            assertEquals(901, stores.fixes.between(session().id, start, start + 60.minutes).size)
        }

    /** Before the first fix there is nothing in the store either. */
    @Test
    fun aShortTrackIsInMemory() =
        runTest {
            track.add(fix(20.0))
            assertFalse(track.around(at(0), window).isPast)
        }
}
