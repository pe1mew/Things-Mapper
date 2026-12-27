// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.MemorySettings
import nl.pe1mew.thingsmapper.testing.ScriptedPositionSource
import nl.pe1mew.thingsmapper.testing.ScriptedReceivers
import nl.pe1mew.thingsmapper.testing.ScriptedTransport
import nl.pe1mew.thingsmapper.testing.VirtualClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** About where the user is, from the mobile network (FDS-4.1, TC-PO-22). */
@OptIn(ExperimentalCoroutinesApi::class)
class ApproximatePositionTest {
    private val network = ScriptedPositionSource()
    private val gps =
        ScriptedReceivers(hasPorts = false, PositionLabel.GPS, "gps-fake").also { it.about = network }
    private val other = ScriptedReceivers(hasPorts = false, PositionLabel.FUSED, "fused-fake")
    private val settings = MemorySettings()
    private val state = MutableStateFlow<PositionState>(PositionState.Searching)
    private val about = fix(0.0, accuracyM = 800.0, source = PositionLabel.NETWORK)
    private var seen: Fix? = null

    private fun TestScope.look(): Job {
        val clock = VirtualClock(testScheduler)
        val deps = InterfaceDeps(clock, ScriptedTransport(), EpochNanos(0))
        val fixes = approximatePosition(settings, listOf(gps, other), state, deps)
        return backgroundScope.launch { fixes.collect { seen = it } }
    }

    private suspend fun switchOn(source: String = "gps-fake") {
        settings.set(ReceiverSettings.source, source)
        settings.set(ReceiverSettings.approximate, true)
    }

    private fun TestScope.pass(seconds: Int) {
        advanceTimeBy(seconds * 1000L + 1)
        runCurrent()
    }

    @Test
    fun nobodyIsAskedUntilTheUserWantsIt() =
        runTest {
            assertFalse(ReceiverSettings.approximate.default)
            settings.set(ReceiverSettings.source, "gps-fake")
            look()
            pass(60)
            assertEquals(0, network.starts)
        }

    @Test
    fun itHelpsWhileTheReceiverSearches() =
        runTest {
            switchOn()
            look()
            pass(4)
            assertEquals(0, network.starts, "the receiver may have a position in a moment")
            pass(1)
            assertEquals(1, network.starts)
            network.fixes.tryEmit(about)
            runCurrent()
            assertEquals(about, seen)
            state.value = PositionState.Current(fix(9.0))
            runCurrent()
            assertEquals(null, seen)
            assertEquals(SourceStatus.Stopped, network.status.value)
            // The last place is better than about where the user is
            state.value = PositionState.Stale(fix(9.0))
            pass(60)
            assertEquals(1, network.starts)
        }

    @Test
    fun itStopsWithWhoeverLooks() =
        runTest {
            switchOn()
            val map = look()
            pass(5)
            assertEquals(SourceStatus.Running, network.status.value)
            map.cancelAndJoin()
            assertEquals(SourceStatus.Stopped, network.status.value)
        }

    @Test
    fun itStopsWhenItIsSwitchedOff() =
        runTest {
            switchOn()
            look()
            pass(5)
            settings.set(ReceiverSettings.approximate, false)
            runCurrent()
            assertEquals(SourceStatus.Stopped, network.status.value)
        }

    /** Google Play services use the mobile network themselves, and a fixed position needs nothing. */
    @Test
    fun onlyTheReceiverOfThePhoneNeedsIt() =
        runTest {
            look()
            for (source in listOf("fused-fake", ReceiverSettings.MANUAL)) {
                switchOn(source)
                pass(60)
                assertEquals(0, network.starts, source)
            }
        }
}
