// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.ScriptedCue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** TC-AL-01, without the phone. */
class PacketCueTest {
    private suspend fun MapperBed.deliver(seconds: Int) {
        val message = ParseResult.Parsed(uplink(receptionTime = at(seconds)))
        network.links.single().deliver(network.adapter.message("node-1", message, clock.now()))
        pass()
    }

    private fun withCue(
        cue: ScriptedCue,
        test: suspend MapperBed.() -> Unit,
    ) = runTest {
        MapperBed(this).run {
            prepare()
            later { app.cuePackets(cue) }
            app.start()
            pass()
            test()
        }
    }

    @Test
    fun isSilentUntilTheUserWantsIt() {
        val cue = ScriptedCue()
        withCue(cue) {
            deliver(1)
            pass(5.seconds)
            assertEquals(0 to 0, cue.sounds to cue.vibrations)
            stored.set(CueSettings.sound, true)
            deliver(6)
            pass(5.seconds)
            assertEquals(1 to 0, cue.sounds to cue.vibrations)
            stored.set(CueSettings.vibration, true)
            stored.set(CueSettings.sound, false)
            deliver(11)
            assertEquals(1 to 1, cue.sounds to cue.vibrations)
        }
    }

    /** The settling of its position changes a packet, and is no packet. */
    @Test
    fun onePacketGivesOneCue() {
        val cue = ScriptedCue()
        withCue(cue) {
            stored.set(CueSettings.sound, true)
            deliver(0)
            pass(30.seconds)
            assertEquals(1, cue.sounds)
        }
    }

    @Test
    fun packetsThatComeTogetherDoNotRattle() {
        val cue = ScriptedCue()
        withCue(cue) {
            stored.set(CueSettings.sound, true)
            for (n in 1..5) {
                deliver(n)
                pass(50.milliseconds)
            }
            pass(5.seconds)
            assertEquals(2, cue.sounds)
        }
    }

    @Test
    fun aDeviceThatCannotVibrateIsNotAsked() {
        val cue = ScriptedCue(canVibrate = false)
        withCue(cue) {
            stored.set(CueSettings.vibration, true)
            deliver(1)
            assertEquals(0, cue.vibrations)
        }
    }
}
