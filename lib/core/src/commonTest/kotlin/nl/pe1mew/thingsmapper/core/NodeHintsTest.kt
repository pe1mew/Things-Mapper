// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals

/** FDS-4.6: a node with GPS that sends no position, and one that turns out to have GPS. */
class NodeHintsTest {
    private val MapperBed.hints get() = app.hints.hints.value
    private val here = NodePosition.Found(52.0, 6.0)
    private val undecoded = NodePosition.Missing(NoPositionReason.NOT_DECODED)
    private val noFix = NodePosition.Missing(NoPositionReason.NO_FIX)
    private val gps = NodeMode(PositionMode.NODE, setByUser = false)

    private suspend fun MapperBed.map(mode: NodeMode) {
        prepare(profile.withMode("node-1", mode))
        app.start()
        pass()
    }

    private fun MapperBed.hear(vararg positions: NodePosition) =
        positions.forEach {
            val uplink = ParseResult.Parsed(uplink(nodePosition = it, receptionTime = clock.now()))
            network.links.last().deliver(network.adapter.message("node-1", uplink, clock.now()))
            pass()
        }

    @Test
    fun threeMessagesInARowWithoutAPositionAreTold() =
        onMapper {
            map(gps)
            hear(undecoded, undecoded, here, undecoded, undecoded)
            assertEquals(emptyList(), hints)
            hear(noFix)
            assertEquals(listOf<NodeHint>(NodeHint.NoPosition("node-1", NoPositionReason.NO_FIX)), hints)
            // Solved, and in this session not told again
            hear(here)
            assertEquals(emptyList(), hints)
            hear(noFix, noFix, noFix, noFix)
            assertEquals(emptyList(), hints)
            app.sessions.stop()
            app.start()
            pass()
            hear(noFix, noFix)
            assertEquals(emptyList(), hints)
            hear(noFix)
            assertEquals(1, hints.size)
        }

    @Test
    fun aNodeThatTakesThePositionOfTheAppHasNoHint() =
        onMapper {
            map(NodeMode(PositionMode.APP, setByUser = true))
            hear(undecoded, undecoded, undecoded, here)
            assertEquals(emptyList(), hints)
        }

    @Test
    fun aChangeIsToldAndCanBeUndone() =
        onMapper {
            map(NodeMode(PositionMode.APP, setByUser = false))
            hear(here, here)
            val hint = NodeHint.SendsPosition("node-1", profile.id)
            assertEquals(listOf<NodeHint>(hint), hints)
            app.hints.undo(hint)
            pass()
            assertEquals(emptyList(), hints)
            val now =
                stores.profiles
                    .profiles()
                    .first()
                    .single()
            assertEquals(NodeMode(PositionMode.APP, setByUser = true), now.modeOf("node-1"))
            hear(here)
            assertEquals(emptyList(), hints)
            // The session does as the user says, and there is no fix of the app
            assertEquals(1, measurements().count { it.position == null })
        }

    @Test
    fun theNextSessionBeginsWithoutHints() =
        onMapper {
            map(NodeMode(PositionMode.APP, setByUser = false))
            hear(here)
            app.sessions.stop()
            pass()
            assertEquals(1, hints.size)
            app.start()
            pass()
            assertEquals(emptyList(), hints)
        }
}
