// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.ScriptedPositionSource
import nl.pe1mew.thingsmapper.testing.VirtualClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class CurrentPositionTest {
    private val gps = ScriptedPositionSource()
    private val network = ScriptedPositionSource()
    private val seen = mutableListOf<Fix>()

    private fun onPosition(test: suspend TestScope.(CurrentPosition, VirtualClock) -> Unit) =
        runTest {
            val clock = VirtualClock(testScheduler)
            test(CurrentPosition(listOf(gps, network), clock, backgroundScope) { PositionSettings() }, clock)
        }

    private fun TestScope.follow(position: CurrentPosition): Job =
        backgroundScope.launch { position.fixes.collect { seen += it } }.also { runCurrent() }

    private fun TestScope.pass(seconds: Double) {
        testScheduler.advanceTimeBy(seconds.seconds)
        runCurrent()
    }

    private fun TestScope.send(
        fix: Fix,
        from: ScriptedPositionSource = gps,
    ) = from.fixes.tryEmit(fix).also { runCurrent() }

    /** REQ-NF-007: a receiver uses power only while a session or the map needs it. */
    @Test
    fun theSourcesRunWhileSomebodyFollows() =
        onPosition { position, _ ->
            assertEquals(0, gps.starts)
            val session = follow(position)
            val map = follow(position)
            assertEquals(listOf(1, 1), listOf(gps.starts, network.starts))
            assertEquals(PositionState.Searching, position.state.value)
            session.cancelAndJoin()
            runCurrent()
            assertEquals(SourceStatus.Running, gps.status.value)
            map.cancelAndJoin()
            runCurrent()
            assertEquals(SourceStatus.Stopped, gps.status.value)
            assertEquals(PositionState.NoSource(null), position.state.value)
            follow(position)
            assertEquals(2, gps.starts)
        }

    /** TC-PO-02, FDS §5.1. */
    @Test
    fun aCoarseFixWaitsUntilTheBetterOneExpires() =
        onPosition { position, _ ->
            follow(position)
            val good = fix(0.0)
            val coarse = fix(2.0, accuracyM = 800.0, source = PositionLabel.NETWORK)
            send(good)
            pass(2.0)
            send(coarse, network)
            pass(7.9)
            assertEquals(PositionState.Current(good), position.state.value)
            pass(0.2)
            assertEquals(PositionState.Current(coarse), position.state.value)
            pass(1.8)
            assertEquals(PositionState.Current(coarse), position.state.value)
            pass(0.2)
            assertEquals(PositionState.Stale(coarse), position.state.value)
            send(fix(12.1))
            assertEquals(PositionState.Current(fix(12.1)), position.state.value)
            assertEquals(listOf(good, coarse, fix(12.1)), seen)
        }

    @Test
    fun aProblemShowsWhenNoSourceWorks() =
        onPosition { position, _ ->
            follow(position)
            send(fix(0.0))
            gps.status.value = SourceStatus.Unavailable(SourceProblem.NOT_CONNECTED)
            runCurrent()
            assertEquals(PositionState.Current(fix(0.0)), position.state.value)
            network.status.value = SourceStatus.Unavailable(SourceProblem.SWITCHED_OFF)
            runCurrent()
            assertEquals(PositionState.NoSource(SourceProblem.NOT_CONNECTED), position.state.value)
            gps.status.value = SourceStatus.Running
            runCurrent()
            assertEquals(PositionState.Current(fix(0.0)), position.state.value)
        }

    /** TDS-10.5: the clock of a Raspberry Pi may be an hour behind. */
    @Test
    fun theFixesTellTheTime() =
        onPosition { position, clock ->
            clock.offset = (-1).hours
            assertEquals(at(-3600), position.now())
            follow(position)
            send(fix(0.0))
            pass(0.75)
            assertEquals(at(0.75), position.now())
            assertEquals(PositionState.Current(fix(0.0)), position.state.value)
            // One that was long under way sets nothing back, and the network knows no time
            send(fix(-5.0))
            send(fix(300.0, source = PositionLabel.NETWORK), network)
            assertEquals(at(0.75), position.now())
        }

    @Test
    fun aReceiverMayRecoverFromAWrongTime() =
        onPosition { position, _ ->
            follow(position)
            send(fix(5000.0))
            repeat(12) {
                pass(1.0)
                send(fix(it + 1.0))
            }
            assertEquals(PositionState.Current(fix(12.0)), position.state.value)
            assertEquals(at(12), position.now())
        }

    @Test
    fun aFixThatComesLateIsNoNews() =
        onPosition { position, _ ->
            follow(position)
            send(fix(0.0))
            testScheduler.advanceTimeBy(500.milliseconds)
            send(fix(-2.0))
            assertEquals(listOf(fix(0.0)), seen)
        }
}
