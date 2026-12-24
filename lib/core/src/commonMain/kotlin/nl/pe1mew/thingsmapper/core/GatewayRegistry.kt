// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** The gateways of the running session, so that an uplink needs no read from the database (FDS-5.3). */
internal class GatewayRegistry(
    known: List<Gateway>,
) {
    private val entries = known.associateBy { it.networkId to it.gatewayId }.toMutableMap()

    /** Takes in the [receptions] of one uplink; returns the entries to store. */
    fun seen(
        receptions: List<Reception>,
        at: EpochNanos,
    ): List<Gateway> =
        receptions
            .map { reception ->
                val key = reception.networkId to reception.gatewayId
                entries[key] = entries[key]?.updatedBy(reception, at) ?: Gateway.of(reception, at)
                key
            }.distinct()
            .map(entries::getValue)
}
