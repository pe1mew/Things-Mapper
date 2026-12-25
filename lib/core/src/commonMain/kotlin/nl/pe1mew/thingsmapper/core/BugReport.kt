// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.first

/**
 * What a developer needs to understand a fault (FDS-13.2), without a secret in it and with all times in UTC. The
 * [settings] are lines of the caller, who knows them all. The messages say where the user was, so that they are only
 * in it [withMessages].
 */
public suspend fun Mapper.bugReport(
    settings: List<String>,
    withMessages: Boolean,
): List<ReportFile> {
    val clean = diagnostics.clean
    val events = stores.events.events().first()
    return listOfNotNull(
        ReportFile("report.txt", clean(reportText(settings))),
        ReportFile("events.log", events.joinToString("") { clean(it.line()) + "\n" }),
        ReportFile("messages.json", diagnostics.messagesText()).takeIf { withMessages },
    )
}

private fun DiagnosticsEvent.line() = "${Rfc3339.format(at)} ${kind.name.lowercase()} $message".replace('\n', ' ')

private suspend fun Mapper.reportText(settings: List<String>): String {
    val parts =
        listOf(
            "Things Mapper bug report" to
                listOf(
                    "All times are in UTC",
                    "Made at: ${Rfc3339.format(clock.now())}",
                    "Version: ${app.version}, of ${Rfc3339.format(app.builtAt)}",
                    "Platform: ${app.platform}, ${app.system}",
                    "Installation id: ${installation.get().value}",
                ),
            "Profiles" to
                stores.session.profiles
                    .profiles()
                    .first()
                    .map { it.line() },
            "Settings that are not at their default" to settings,
            "Now" to
                listOf("Session: ${sessions.state.value.name()}", "Position: ${position.state.value.line()}") +
                sessions.links.value.values
                    .map { "Link: ${it.line()}" } +
                uploads.status.values.map { it.value.line() },
            "Since the start of the session" to diagnostics.counters.value.lines(),
            "Uploads of the newest session" to newestUploads(),
        )
    return parts.joinToString("\n") { (title, lines) ->
        (listOf(title) + lines.ifEmpty { listOf("none") }.map { "  $it" }).joinToString("\n", postfix = "\n")
    }
}

/** Host and ids only: a name may be that of a person. */
private fun Profile.line(): String {
    val ids = listOfNotNull(applicationId, tenantId, topicPrefix, topicOverride)
    val nodes = if (allNodes) "all nodes" else "nodes $deviceIds"
    val modes = positionModes.entries.joinToString { (node, mode) -> "$node ${mode.mode}" }
    return "$type at $host:$port, TLS ${if (tls) "on" else "off"}, ids $ids, $nodes, positions [$modes], " +
        "own authority ${if (caCertificate == null) "no" else "yes"}, uploads $contribute and $sendToCustom"
}

private fun SessionState.name() =
    when (this) {
        is SessionState.Idle -> "none"
        is SessionState.Starting -> "starts"
        is SessionState.Running -> "runs"
        is SessionState.Stopping -> "stops"
        is SessionState.Error -> "ended, ${error.text()}"
    }

private fun LinkState.line() = happened()?.let { (type, detail) -> DiagnosticsEvent.message(type, detail) } ?: "none"

/** Without the place itself: a report may be put where everybody can read it. */
private fun PositionState.line(): String {
    val (type, detail) = happened()
    val fix = (this as? PositionState.Current)?.fix
    val quality = fix?.run { ", accuracy $accuracyM m, HDOP $hdop, $satellites satellites" }.orEmpty()
    return DiagnosticsEvent.message(type, detail) + quality
}

private fun UploadStatus.line() =
    with(state) {
        val pause = pausedSince?.let { ", paused since ${Rfc3339.format(it)}: $pauseReason" }.orEmpty()
        "Upload to $target: $activity, $waiting waiting, last answer: ${lastStatus ?: "none"}$pause"
    }

private fun Counters.lines() =
    listOf(
        "Messages: $messages, of other nodes $notMapped, no uplink $ignored, not readable $parseErrors",
        "Queue: $queueDepth now, $deepestQueue at most, $dropped dropped",
        "Reconnects: $reconnects",
        "Delay: $delays, $late late",
        "Withheld: ${withheld.ifEmpty { "none" }}",
    )

private suspend fun Mapper.newestUploads(): List<String> {
    val all = stores.session.sessions
    val newest = all.sessions().first().firstOrNull()
    val summary = newest?.let { all.summary(it.id).first() } ?: return emptyList()
    val session = "${summary.measurements} measurements, ${summary.withPosition} with a position"
    return listOf(session) + summary.uploads.map { (target, counts) -> "$target: $counts" }
}
