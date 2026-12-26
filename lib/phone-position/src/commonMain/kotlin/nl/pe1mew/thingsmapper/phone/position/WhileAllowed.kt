// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.phone.position

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.PositionSource
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.SourceStatus
import kotlin.time.Duration.Companion.seconds

/** Listens while it is started, from the moment that the user lets the app know the position (FDS-4.1). */
public abstract class WhileAllowed(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val isAllowed: () -> Boolean,
) : PositionSource {
    private val mutableFixes =
        MutableSharedFlow<Fix>(extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val mutableStatus = MutableStateFlow<SourceStatus>(SourceStatus.Stopped)
    private val changing = Mutex()
    private var job: Job? = null

    override val fixes: Flow<Fix> = mutableFixes.asSharedFlow()
    override val status: StateFlow<SourceStatus> = mutableStatus.asStateFlow()

    override suspend fun start(): Unit =
        changing.withLock {
            if (job == null) job = CoroutineScope(dispatcher).launch { run() }
        }

    override suspend fun stop(): Unit =
        changing.withLock {
            job?.cancelAndJoin()
            job = null
            mutableStatus.value = SourceStatus.Stopped
        }

    private suspend fun run() {
        // Android tells an app nothing when the user gives it a permission
        while (!isAllowed()) {
            tell(SourceProblem.NO_PERMISSION)
            delay(LOOK_AGAIN)
        }
        listen()
    }

    /** Brings the fixes with [emit] until it is cancelled. */
    protected abstract suspend fun listen()

    protected fun emit(fix: Fix) {
        mutableFixes.tryEmit(fix)
    }

    /** Null when nothing is wrong. */
    protected fun tell(problem: SourceProblem?) {
        mutableStatus.value = problem?.let { SourceStatus.Unavailable(it) } ?: SourceStatus.Running
    }

    private companion object {
        val LOOK_AGAIN = 1.seconds
    }
}
