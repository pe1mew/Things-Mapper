// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import nl.pe1mew.thingsmapper.core.PacketCue

/** Counts what a phone would let hear and feel. */
public class ScriptedCue(
    override val canVibrate: Boolean = true,
) : PacketCue {
    public var sounds: Int = 0
    public var vibrations: Int = 0

    override fun sound() {
        sounds++
    }

    override fun vibrate() {
        vibrations++
    }
}
