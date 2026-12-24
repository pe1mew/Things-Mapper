// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration.Companion.seconds

/** Finds uplinks that arrive once more (FDS-3.5). */
internal class Duplicates {
    private data class Key(
        val binding: BindingId,
        val device: DeviceIds,
        val fCnt: Long,
    )

    private val recent = LinkedHashMap<Key, Measurement>()

    /** The measurement of the same uplink that is known already. */
    fun firstOf(measurement: Measurement): Measurement? =
        measurement.key()?.let(recent::get)?.takeIf { (it.time - measurement.time).absoluteValue <= WINDOW }

    /** Keeps a new [measurement], or a known one with more receptions. */
    fun remember(measurement: Measurement) {
        val key = measurement.key() ?: return
        recent[key] = measurement
        if (recent.size > MOST) recent.remove(recent.keys.first())
    }

    /** Takes the final position over, unless a later uplink has the place of this one. */
    fun settled(measurement: Measurement) {
        val key = measurement.key() ?: return
        if (recent[key]?.id == measurement.id) recent[key] = measurement
    }

    private fun Measurement.key() = fCnt?.let { Key(bindingId, device, it) }

    private companion object {
        val WINDOW = 30.seconds

        /** More than arrive in the window at 10 messages a second. */
        const val MOST = 500
    }
}
