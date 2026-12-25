// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** What the diagnostics keep of a change, or of a failure: a type and what it is about. */
internal typealias Happened = Pair<EventType, String?>

/** Null for one that is no news. */
internal fun LinkState.happened(): Happened? =
    when (this) {
        LinkState.Disconnected -> null
        LinkState.Connecting -> EventType.CONNECTING to null
        LinkState.Subscribing -> EventType.SUBSCRIBING to null
        LinkState.Connected -> EventType.CONNECTED to null
        is LinkState.Backoff -> EventType.LINK_RETRY to error.text()
        is LinkState.Failed -> EventType.LINK_FAILED to error.text()
    }

internal fun PositionState.happened(): Happened =
    when (this) {
        is PositionState.NoSource -> EventType.NO_SOURCE to "${problem ?: "stopped"}"
        PositionState.Searching -> EventType.SEARCHING to null
        is PositionState.Current -> EventType.FIX to fix.source.label
        is PositionState.Stale -> EventType.FIX_EXPIRED to null
    }

private fun LinkError.text(): String =
    when (this) {
        is LinkError.Transport -> "$problem, $message"

        is LinkError.Certificate -> "certificate of $subject by $issuer"

        LinkError.NotAuthorised, LinkError.SubscriptionRefused, LinkError.PlaintextNotAcknowledged,
        LinkError.NoAnswer,
        -> "$this"
    }

internal fun SessionError.text(): String =
    when (this) {
        is SessionError.Link -> error.text()
        is SessionError.Storage -> "Storage, $message"
        is SessionError.Internal -> "Internal, $message"
        SessionError.PermissionWithdrawn -> "$this"
    }
