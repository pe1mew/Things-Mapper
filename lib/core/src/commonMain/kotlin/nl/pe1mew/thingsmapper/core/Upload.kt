// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** Names the upload queue of a target. */
public enum class TargetId {
    TTNMAPPER,
    CUSTOM,
}

public enum class PayloadFormat {
    INGRESS_V4,
    TTS_UPLINK,
}

/** The verdict of the upload check (FDS-10.5). */
public sealed interface CheckResult {
    public data object Pass : CheckResult

    /** [rule] is the number in doc 09 §6; [value] is what broke it, as it would have been sent. */
    public data class Withheld(
        val rule: Int,
        val reason: WithheldReason,
        val value: String,
    ) : CheckResult
}

public enum class WithheldReason {
    SATELLITES,
    ACCURACY,
    HDOP,
    POSITION,
}

/** What an answer means for a measurement, by the success rule of FDS-10.2. */
public sealed interface UploadResult {
    public data object Done : UploadResult

    /** Timeout, connection error, HTTP 5xx or 429: says nothing about the measurement. */
    public data object Retry : UploadResult

    public data class Rejected(
        val message: String?,
    ) : UploadResult

    public data object EndpointNotFound : UploadResult

    public data object AccessRefused : UploadResult

    public data object UnexpectedAnswer : UploadResult
}

public enum class OutboxState {
    PENDING,
    IN_FLIGHT,
    DONE,
    RETRY,
    REJECTED,
    EXPIRED,
    DISCARDED,
    WITHHELD,
}

public data class OutboxItem(
    val measurementId: MeasurementId,
    val target: TargetId,
    val state: OutboxState,
    val nextAttemptAt: EpochNanos,
    val attempts: Int = 0,
    /** Elapsed time in which sending was possible; the item expires after 24 h of it. */
    val sendableMs: Long = 0,
    val checkResult: CheckResult.Withheld? = null,
    val lastError: String? = null,
    val lastResponse: String? = null,
)

public enum class PauseReason {
    ENDPOINT_NOT_FOUND,
    ACCESS_REFUSED,
    UNEXPECTED_ANSWER,
    NO_ANSWER,
}

/** What is remembered of a target between requests, also over a restart (FDS-10.2). */
public data class TargetState(
    val target: TargetId,
    /** Answers that say that nobody takes uploads there: not found, access refused, unexpected. */
    val failuresInARow: Int = 0,
    /** Requests without an answer; from the third one on only the oldest item is tried. */
    val silentInARow: Int = 0,
    /** Elapsed time without any answer in which sending was possible. */
    val silentMs: Long = 0,
    val pausedSince: EpochNanos? = null,
    val pauseReason: PauseReason? = null,
    val lastStatus: String? = null,
    val lastAttemptAt: EpochNanos? = null,
    val nextProbeAt: EpochNanos? = null,
)
