// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.serial

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.PositionSource
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.SourceStatus
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/** An open port, which is only read. */
internal interface SerialInput {
    /** Waits a moment at most. Returns the number of bytes, 0 when none came, or less when the port is gone. */
    suspend fun read(buffer: ByteArray): Int

    fun close()
}

internal sealed interface Opened {
    class Port(
        val input: SerialInput,
    ) : Opened

    class Refused(
        val problem: SourceProblem,
    ) : Opened
}

/** Reads a receiver on a serial port (document 13), and tries the port again after an error. */
internal class NmeaSerialSource(
    private val clock: Clock,
    private val builtAt: EpochNanos,
    private val reading: CoroutineDispatcher,
    private val open: () -> Opened,
) : PositionSource {
    private val mutableFixes =
        MutableSharedFlow<Fix>(extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val mutableStatus = MutableStateFlow<SourceStatus>(SourceStatus.Stopped)
    private val mutableFaulty = MutableStateFlow(0L)
    private val changing = Mutex()
    private var job: Job? = null

    override val fixes: Flow<Fix> = mutableFixes.asSharedFlow()
    override val status: StateFlow<SourceStatus> = mutableStatus.asStateFlow()
    override val faulty: StateFlow<Long> = mutableFaulty.asStateFlow()

    override suspend fun start(): Unit =
        changing.withLock {
            if (job == null) job = CoroutineScope(reading).launch { run() }
        }

    override suspend fun stop(): Unit =
        changing.withLock {
            job?.cancelAndJoin()
            job = null
            mutableStatus.value = SourceStatus.Stopped
        }

    private suspend fun run() {
        var hasWorked = false
        var isRefused = false
        while (true) {
            when (val opened = open()) {
                is Opened.Port -> {
                    hasWorked = true
                    isRefused = false
                    try {
                        read(opened.input)
                    } finally {
                        opened.input.close()
                    }
                    mutableStatus.value = SourceStatus.Unavailable(SourceProblem.NOT_CONNECTED)
                }

                is Opened.Refused -> {
                    // A receiver that is plugged in again gets its rights a moment later than its name, and a
                    // session ends when they are withdrawn (FDS-2.2): so only the second time in a row counts
                    val isTooEarly = opened.problem == SourceProblem.NO_PERMISSION && hasWorked && !isRefused
                    isRefused = opened.problem == SourceProblem.NO_PERMISSION
                    val problem = if (isTooEarly) SourceProblem.NOT_CONNECTED else opened.problem
                    mutableStatus.value = SourceStatus.Unavailable(problem)
                }
            }
            delay(RETRY)
        }
    }

    /** Until the port is gone. */
    private suspend fun read(input: SerialInput) {
        val lines = Lines()
        val positions = NmeaPositions(builtAt)
        val buffer = ByteArray(BUFFER)
        var lastRight = clock.monotonicNanos()
        mutableStatus.value = SourceStatus.Running
        while (true) {
            currentCoroutineContext().ensureActive()
            val count = input.read(buffer)
            if (count < 0) return
            for (line in lines.add(buffer, count)) {
                when (val result = positions.read(line)) {
                    is NmeaPositions.Result.Faulty -> {
                        mutableFaulty.update { it + 1 }
                    }

                    is NmeaPositions.Result.Right -> {
                        lastRight = clock.monotonicNanos()
                        mutableStatus.value = SourceStatus.Running
                        result.fix?.let(mutableFixes::tryEmit)
                    }
                }
            }
            if ((clock.monotonicNanos() - lastRight).nanoseconds >= SILENCE) {
                mutableStatus.value = SourceStatus.Unavailable(SourceProblem.UNREADABLE)
            }
        }
    }

    private companion object {
        val RETRY = 5.seconds

        /** Without a right sentence for this long the speed or the device is wrong. */
        val SILENCE = 5.seconds
        const val BUFFER = 1024
    }
}
