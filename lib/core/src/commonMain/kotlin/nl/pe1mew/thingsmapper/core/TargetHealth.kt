// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/** What an answer changed for the target as a whole. */
internal enum class HealthChange {
    NONE,
    PAUSED,

    /** The target answers again: what waits may go. */
    RECOVERED,
}

/**
 * Whether a target takes requests at the moment, judged by its answers (FDS-10.2): it pauses after
 * three answers in a row that nobody takes uploads there, or after a day without any answer. Its time
 * is that in which a request was possible, so neither a dead spot nor a restart makes anything expire.
 */
internal class TargetHealth(
    state: TargetState,
    private val clock: Clock,
) {
    var state: TargetState = state.withProbeWithin(clock.now())
        private set
    private var measuredAt = clock.monotonicNanos()

    val time = SendableTime()
    private var silent = state.silentMs.milliseconds

    /** No request before this time: the server asked for it, or only the oldest item is tried. */
    private var notBefore: EpochNanos? = null

    /** The first item of a session may try a paused target. */
    private var mayProbe = false

    val isPaused: Boolean get() = state.pausedSince != null
    val isHeld: Boolean get() = !isPaused && state.silentInARow >= IN_A_ROW

    /** One request at a time while the target does not answer as it should. */
    val atOnce: Int get() = if (state.failuresInARow + state.silentInARow > 0) 1 else AT_ONCE

    /** Counts the time since the last call, in which there was a [network] or not. */
    fun pass(network: Boolean) {
        val now = clock.monotonicNanos()
        val passed = (now - measuredAt).nanoseconds
        measuredAt = now
        if (network && !isPaused) {
            if (state.silentInARow > 0) silent += passed
            if (!isHeld) time.pass(passed)
        }
    }

    /** How long no request may go to the target. */
    fun untilAllowed(): Duration {
        val now = clock.now()
        val asked = notBefore?.let { it - now } ?: Duration.ZERO
        val probe = state.nextProbeAt?.takeIf { isPaused && !mayProbe }?.let { it - now } ?: Duration.ZERO
        return maxOf(asked, probe, Duration.ZERO)
    }

    /** The next request is the probe; the one after it comes a day later. */
    fun probing() {
        mayProbe = false
        state = state.copy(nextProbeAt = clock.now() + DAY)
    }

    fun allowProbe() {
        mayProbe = isPaused
    }

    /** The network is back: an attempt at once. */
    fun networkIsBack() {
        if (isHeld) notBefore = null
    }

    /** *Retry now*, or other settings: as if nothing had happened. */
    fun forgive() {
        notBefore = null
        recover()
    }

    fun judge(
        result: UploadResult,
        status: String,
    ): HealthChange {
        val wasPaused = isPaused
        val wasHeld = isHeld
        val refusal = result.asRefusal()
        when {
            refusal != null -> refuse(refusal)
            result == UploadResult.Retry -> state = state.unanswered(silent)
            else -> recover()
        }
        state = state.copy(lastStatus = status, lastAttemptAt = clock.now())
        if (isHeld && silent >= DAY) state = state.paused(PauseReason.NO_ANSWER, clock.now())
        return when {
            isPaused && !wasPaused -> HealthChange.PAUSED
            (wasPaused || wasHeld) && !isPaused && !isHeld -> HealthChange.RECOVERED
            else -> HealthChange.NONE
        }
    }

    /** The [item] after an attempt that did not settle it: when it is tried again, or that it has expired. */
    fun retry(
        item: OutboxItem,
        askedToWait: Duration?,
    ): OutboxItem {
        val spent = time.spentOn(item)
        val attempts = item.attempts + 1
        val left = if (isHeld) DAY - silent else DAY - spent
        val step = waits[minOf(attempts, waits.size) - 1]
        val wait = if (isPaused) step else minOf(step, maxOf(left, Duration.ZERO))
        val now = clock.now()
        if (isHeld) notBefore = now + wait
        if (askedToWait != null) notBefore = now + askedToWait.coerceIn(wait, DAY)
        val hasExpired = !isPaused && !isHeld && spent >= DAY
        return item.copy(
            state = if (hasExpired) OutboxState.EXPIRED else OutboxState.RETRY,
            attempts = attempts,
            sendableMs = spent.inWholeMilliseconds,
            nextAttemptAt = now + wait,
        )
    }

    private fun refuse(reason: PauseReason) {
        silent = Duration.ZERO
        state = state.refused()
        if (!isPaused) notBefore = null
        if (!isPaused && state.failuresInARow >= IN_A_ROW) state = state.paused(reason, clock.now())
    }

    private fun recover() {
        silent = Duration.ZERO
        if (isPaused || isHeld) notBefore = null
        state = TargetState(state.target, lastStatus = state.lastStatus, lastAttemptAt = state.lastAttemptAt)
    }
}

/** The time in which waiting items could have been sent; only that makes them expire. */
internal class SendableTime {
    private var total = Duration.ZERO
    private val triedAt = mutableMapOf<MeasurementId, Duration>()

    fun pass(time: Duration) {
        total += time
    }

    fun startOf(item: OutboxItem) {
        if (item.attempts == 0) triedAt[item.measurementId] = total
    }

    /** Since the first attempt; what passed between the last one and a restart is not known, and left out. */
    fun spentOn(item: OutboxItem): Duration {
        val since = total - (triedAt[item.measurementId] ?: Duration.ZERO)
        triedAt[item.measurementId] = total
        return item.sendableMs.milliseconds + since
    }

    fun endOf(item: OutboxItem) {
        triedAt -= item.measurementId
    }
}

private const val IN_A_ROW = 3
private const val AT_ONCE = 2
private val DAY = 24.hours

/** The longest wait between two attempts (FDS-10.2). */
internal val LONGEST_WAIT = 1.hours

/** After the first, the second … attempt; the last one goes on. */
private val waits = listOf(5.seconds, 30.seconds, 2.minutes, 10.minutes, 30.minutes, LONGEST_WAIT)

/** Null for an answer that does not speak against the target as a whole. */
private fun UploadResult.asRefusal(): PauseReason? =
    when (this) {
        UploadResult.EndpointNotFound -> PauseReason.ENDPOINT_NOT_FOUND
        UploadResult.AccessRefused -> PauseReason.ACCESS_REFUSED
        UploadResult.UnexpectedAnswer -> PauseReason.UNEXPECTED_ANSWER
        UploadResult.Done, UploadResult.Retry, is UploadResult.Rejected -> null
    }

private fun TargetState.refused() = copy(failuresInARow = failuresInARow + 1, silentInARow = 0, silentMs = 0)

private fun TargetState.unanswered(silent: Duration) =
    copy(silentInARow = silentInARow + 1, silentMs = silent.inWholeMilliseconds)

private fun TargetState.paused(
    reason: PauseReason,
    now: EpochNanos,
) = copy(pausedSince = now, pauseReason = reason, nextProbeAt = now + DAY)

/** The clock may have been wrong when the time was written. */
private fun TargetState.withProbeWithin(now: EpochNanos) = copy(nextProbeAt = nextProbeAt?.let { minOf(it, now + DAY) })
