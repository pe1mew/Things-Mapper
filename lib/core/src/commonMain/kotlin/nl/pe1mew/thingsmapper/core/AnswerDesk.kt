// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Decides what an answer means for its item and its target, and stores both (FDS §5.3). */
internal class AnswerDesk(
    private val health: TargetHealth,
    private val services: UploadServices,
    private val maker: RequestMaker,
) {
    private val outbox = services.stores.outbox

    /** What the database refuses is stored later: no answer is lost. */
    private val unsaved = ArrayDeque<OutboxItem>()

    /** Throws a [StorageFailure] when the database refuses; a later [flush] stores the [item] then. */
    suspend fun save(item: OutboxItem) {
        unsaved += item
        flush()
    }

    suspend fun flush() {
        while (unsaved.isNotEmpty()) {
            storing { outbox.save(unsaved.first()) }
            unsaved.removeFirst()
        }
    }

    /** An item whose request was broken off, or that never left the device. */
    suspend fun putBack(item: OutboxItem) {
        val state = if (item.attempts == 0) OutboxState.PENDING else OutboxState.RETRY
        save(item.copy(state = state, nextAttemptAt = services.clock.now()))
    }

    suspend fun settle(
        sent: RequestsUnderWay.Sent,
        answer: HttpAnswer,
        hasNetwork: Boolean,
    ) {
        // Without a network a failure says nothing about the target
        if (answer is HttpAnswer.NoAnswer && !hasNetwork) return putBack(sent.item)
        val before = health.state
        val result = sent.prepared.port.classify(answer)
        val change = health.judge(result, answer.text())
        // Before the item is stored: after a refusal that one waits its turn
        if (change == HealthChange.RECOVERED) storing { outbox.hasten(health.state.target) }
        val item = sent.item.with(answer, result)
        val stored =
            when (result) {
                UploadResult.Done -> item.copy(state = OutboxState.DONE)
                is UploadResult.Rejected -> item.copy(state = OutboxState.REJECTED)
                else -> health.retry(item, (answer as? HttpAnswer.Response)?.retryAfter())
            }
        if (stored.state != OutboxState.RETRY) health.time.endOf(stored)
        save(if (result == UploadResult.Done) stored else maker.undelivered(stored, sent.prepared.session))
        if (health.state.isWorthSaving(before)) storing { services.targets.save(health.state) }
        report(change, result, answer)
    }

    private suspend fun report(
        change: HealthChange,
        result: UploadResult,
        answer: HttpAnswer,
    ) {
        val happened =
            when (change) {
                HealthChange.PAUSED -> EventType.UPLOAD_PAUSED to "${health.state.pauseReason}, ${answer.text()}"
                HealthChange.RECOVERED -> EventType.UPLOAD_RESUMED to answer.text()
                HealthChange.NONE -> EventType.UPLOAD_REJECTED to answer.text(result)
            }
        val isNews = change != HealthChange.NONE || result is UploadResult.Rejected
        if (isNews) services.diagnostics.record(happened.first, "${health.state.target}, ${happened.second}")
    }

    private fun OutboxItem.with(
        answer: HttpAnswer,
        result: UploadResult,
    ) = when (answer) {
        is HttpAnswer.NoAnswer -> copy(lastError = answer.error, lastResponse = null)
        is HttpAnswer.Response -> copy(lastError = null, lastResponse = answer.text(result))
    }
}

/** A success changes nothing worth a write, as long as the target was well before. */
private fun TargetState.isWorthSaving(before: TargetState): Boolean {
    val isWell = pausedSince == null && failuresInARow + silentInARow == 0
    val wasWell = before.pausedSince == null && before.failuresInARow + before.silentInARow == 0
    return !isWell || !wasWell
}

private fun HttpAnswer.Response.retryAfter(): Duration? = retryAfterSeconds?.seconds

private const val LONGEST_TEXT = 300

/** For the diagnostics: the status, with what tells a web page or a redirect from an upload service. */
private fun HttpAnswer.text(result: UploadResult? = null): String =
    when (this) {
        is HttpAnswer.NoAnswer -> {
            error
        }

        is HttpAnswer.Response -> {
            val message = (result as? UploadResult.Rejected)?.message?.let { ": $it" }
            val type = contentType?.let { " $it" }.orEmpty()
            val goal = redirectTo?.let { " to $it" }.orEmpty()
            ("HTTP $status" + (message ?: (type + goal))).take(LONGEST_TEXT)
        }
    }
