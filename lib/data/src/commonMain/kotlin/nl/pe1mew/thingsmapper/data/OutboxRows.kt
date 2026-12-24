// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import nl.pe1mew.thingsmapper.core.CheckResult
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.MeasurementId
import nl.pe1mew.thingsmapper.core.OutboxItem
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.PauseReason
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.TargetState
import nl.pe1mew.thingsmapper.core.WithheldReason
import nl.pe1mew.thingsmapper.data.db.Outbox
import nl.pe1mew.thingsmapper.data.db.Target_state

private const val PARTS = 3

internal fun OutboxItem.toRow(createdAt: EpochNanos) =
    Outbox(
        measurement_id = measurementId.value,
        target = target.name,
        state = state.name,
        attempts = attempts.toLong(),
        next_attempt_at = nextAttemptAt.value,
        sendable_ms = sendableMs,
        check_result = checkResult?.run { "$rule;$reason;$value" },
        last_error = lastError,
        last_response = lastResponse,
        created_at = createdAt.value,
    )

internal fun Outbox.toModel() =
    OutboxItem(
        measurementId = MeasurementId(measurement_id),
        target = TargetId.valueOf(target),
        state = OutboxState.valueOf(state),
        nextAttemptAt = EpochNanos(next_attempt_at),
        attempts = attempts.toInt(),
        sendableMs = sendable_ms,
        checkResult =
            check_result?.split(";", limit = PARTS)?.let { (rule, reason, value) ->
                CheckResult.Withheld(rule.toInt(), WithheldReason.valueOf(reason), value)
            },
        lastError = last_error,
        lastResponse = last_response,
    )

internal fun TargetState.toRow() =
    Target_state(
        target = target.name,
        failures_in_a_row = failuresInARow.toLong(),
        silent_in_a_row = silentInARow.toLong(),
        silent_ms = silentMs,
        paused_since = pausedSince?.value,
        pause_reason = pauseReason?.name,
        last_status = lastStatus,
        last_attempt_at = lastAttemptAt?.value,
        next_probe_at = nextProbeAt?.value,
    )

internal fun Target_state.toModel() =
    TargetState(
        target = TargetId.valueOf(target),
        failuresInARow = failures_in_a_row.toInt(),
        silentInARow = silent_in_a_row.toInt(),
        silentMs = silent_ms,
        pausedSince = paused_since?.let(::EpochNanos),
        pauseReason = pause_reason?.let(PauseReason::valueOf),
        lastStatus = last_status,
        lastAttemptAt = last_attempt_at?.let(::EpochNanos),
        nextProbeAt = next_probe_at?.let(::EpochNanos),
    )
