// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import nl.pe1mew.thingsmapper.testing.RecordedMessage
import nl.pe1mew.thingsmapper.testing.ReplayLink
import nl.pe1mew.thingsmapper.testing.ReplayPositionSource
import nl.pe1mew.thingsmapper.testing.Timeline
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** TC-PO-09, with a track made up for it: a fix every second, but none from 60 to 120 s. */
class TunnelTest {
    private val timeline = Timeline(from = start, start = start)
    private val track = ((0..60) + (120..180)).map { fix(it.toDouble(), lat = 52.0 + it / 1000.0) }

    @Test
    fun nothingIsPlacedInsideATunnel() =
        onBed(receiver = { clock, scope -> ReplayPositionSource(track, timeline, clock, scope) }) {
            // Received 0.1 s before every whole second, and delivered 0.3 s later
            val received = (1..180).map { it - 0.1 }
            val recording =
                received.mapIndexed { i, seconds ->
                    val uplink =
                        uplink(
                            listOf(reception(-90.0)),
                            NodePosition.Missing(NoPositionReason.NOT_DECODED),
                            at(seconds),
                        ).copy(fCnt = i.toLong(), time = at(seconds), device = DeviceIds("app", "node-1", null))
                    val raw = adapter.message("node-1", ParseResult.Parsed(uplink), at(seconds))
                    RecordedMessage(at(seconds) + 300.milliseconds, "node-1", raw.payload)
                }
            start(binding(link = ReplayLink(recording, timeline, clock)))
            pass(185.seconds)

            val placed = stored().associate { it.fCnt!!.toInt() + 1 to it.position }
            assertEquals((1..180).toSet(), placed.keys)
            for ((second, position) in placed) {
                val method = position?.method
                when (second) {
                    in 1..60, in 121..180 -> {
                        assertEquals(PositionMethod.INTERPOLATED, method, "$second")
                        assertEquals(52.0 + (second - 0.1) / 1000, position!!.lat, 1e-9)
                    }

                    in 61..70 -> {
                        assertEquals(PositionMethod.NEAREST to 52.060, method to assertNotNull(position).lat, "$second")
                    }

                    // Delivered when the first fix after the tunnel is there
                    120 -> {
                        assertEquals(PositionMethod.NEAREST to 52.120, method to position!!.lat)
                    }

                    else -> {
                        assertEquals(null, position, "$second")
                    }
                }
            }
            assertEquals(mapOf(OutboxState.PENDING to 131L), items())
        }
}
