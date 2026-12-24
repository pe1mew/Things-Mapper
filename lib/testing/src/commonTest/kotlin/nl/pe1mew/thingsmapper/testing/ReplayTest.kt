// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SourceStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ReplayTest {
    private val config = LinkConfig("host", 1, tls = true, topics = listOf("other"))
    private val recording =
        listOf(
            10,
            11,
            14,
        ).map { RecordedMessage(exampleTime(it), "t/$it", byteArrayOf(it.toByte())) }

    private fun TestScope.timeline(isMoved: Boolean = false) =
        Timeline(exampleTime(10), VirtualClock(testScheduler).now() + 5.seconds, speed = 2.0, isMoved = isMoved)

    @Test
    fun aLinkGivesTheMessagesAtTheirTimes() =
        runTest {
            val clock = VirtualClock(testScheduler)
            val link = ReplayLink(recording, timeline(), clock)
            val arrived = mutableListOf<Pair<Long, RawMessage>>()
            val collecting = launch { link.messages.collect { arrived += currentTime to it } }
            assertEquals(LinkState.Disconnected, link.state.value)
            val connecting = launch { link.connect(config, Secret("")) }
            advanceTimeBy(60.seconds)
            assertEquals(listOf(5000L, 5500L, 7000L), arrived.map { it.first })
            assertEquals(listOf("t/10", "t/11", "t/14"), arrived.map { it.second.topic })
            assertEquals(exampleTime(7), arrived.last().second.receivedAt)
            // The recording is over, the network is not gone
            assertTrue(connecting.isActive)
            assertEquals(LinkState.Connected, link.state.value)
            link.disconnect()
            runCurrent()
            assertTrue(connecting.isCompleted && collecting.isCompleted)
            assertEquals(LinkState.Disconnected, link.state.value)
        }

    @Test
    fun nothingComesAfterTheEndOfALink() =
        runTest {
            val link = ReplayLink(recording, timeline(), VirtualClock(testScheduler))
            val connecting = launch { link.connect(config, Secret("")) }
            advanceTimeBy(5.2.seconds)
            link.disconnect()
            runCurrent()
            assertFalse(connecting.isActive)
            assertEquals(5200L, currentTime)
            assertEquals(1, link.messages.toList().size)
        }

    @Test
    fun aSourceMovesAlongTheTrack() =
        runTest {
            val track = listOf(10, 11, 40).map { exampleFix(it) }
            val source =
                ReplayPositionSource(track, timeline(isMoved = true), VirtualClock(testScheduler), backgroundScope)
            val fixes = mutableListOf<Pair<Long, Fix>>()
            backgroundScope.launch { source.fixes.collect { fixes += currentTime to it } }
            assertEquals<SourceStatus>(SourceStatus.Stopped, source.status.value)
            source.start()
            assertEquals<SourceStatus>(SourceStatus.Running, source.status.value)
            advanceTimeBy(5.2.seconds)
            assertEquals(listOf(5000L), fixes.map { it.first })
            assertEquals(track[0].copy(time = exampleTime(5)), fixes[0].second)
            source.stop()
            advanceTimeBy(4.seconds)
            assertEquals<SourceStatus>(SourceStatus.Stopped, source.status.value)
            // What it passed in the meantime is over
            source.start()
            source.start()
            advanceTimeBy(60.seconds)
            assertEquals(listOf(5000L, 20_000L), fixes.map { it.first })
        }
}
