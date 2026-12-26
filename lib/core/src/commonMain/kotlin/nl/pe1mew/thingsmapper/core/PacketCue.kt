// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.milliseconds

/** How a device tells of a packet to somebody who does not look at it (FDS-11). It keeps to the silent mode itself. */
public interface PacketCue {
    /** Not every tablet can. */
    public val canVibrate: Boolean

    public fun sound()

    public fun vibrate()
}

/** The settings of the group *Alerts & sounds* (FDS-12.2). */
public object CueSettings {
    public val sound: SettingKey<Boolean> =
        SettingKey.flag("alerts.packetSound", DetailLevel.BASIC, default = false)
    public val vibration: SettingKey<Boolean> =
        SettingKey.flag("alerts.packetVibration", DetailLevel.BASIC, default = false)
}

/** Gives the [cue] for every packet, as the settings say, until it is cancelled. Packets that come together get one. */
public suspend fun Mapper.cuePackets(cue: PacketCue) {
    last.map { it?.arrivedAt }.distinctUntilChanged().drop(1).collect {
        if (settings.observe(CueSettings.sound).value) cue.sound()
        if (cue.canVibrate && settings.observe(CueSettings.vibration).value) cue.vibrate()
        delay(CUES_APART)
    }
}

private val CUES_APART = 500.milliseconds
