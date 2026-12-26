// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile
import kotlin.coroutines.coroutineContext

/**
 * Starts and stops mapping (FDS-2, FDS §5.1). It lives in [scope], as long as the app; at most one
 * session runs at a time.
 */
public class SessionController(
    private val services: SessionServices,
    private val scope: CoroutineScope,
) {
    /** A session from its start to its end. */
    private class Life(
        val session: Session,
        val bindings: List<Binding>,
    ) {
        val ending = CompletableDeferred<Ending>()
        val isOver = CompletableDeferred<Unit>()

        @Volatile
        var run: SessionRun? = null
    }

    private val mutableState = MutableStateFlow<SessionState>(SessionState.Idle())
    private val mutableLinks = MutableStateFlow(emptyMap<BindingId, LinkState>())
    private val mutableEvents =
        MutableSharedFlow<SessionEvent>(extraBufferCapacity = EVENTS, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    @Volatile
    private var life: Life? = null

    public val state: StateFlow<SessionState> = mutableState.asStateFlow()

    /** The links of the session that runs, or of the last one. */
    public val links: StateFlow<Map<BindingId, LinkState>> = mutableLinks.asStateFlow()

    /** Never makes the pipeline wait; a slow collector may miss some and then reads the store. */
    public val events: SharedFlow<SessionEvent> = mutableEvents.asSharedFlow()

    /** Starts a [session] that was made for this. False when one runs already. */
    public fun start(
        session: Session,
        bindings: List<Binding>,
    ): Boolean {
        require(bindings.isNotEmpty()) { "a session needs a binding" }
        val before = state.value
        val isFree = before is SessionState.Idle || before is SessionState.Error
        if (!isFree || !mutableState.compareAndSet(before, SessionState.Starting(session))) return false
        val new = Life(session, bindings)
        life = new
        scope.launch { live(new) }
        return true
    }

    /** *Stop*: returns when nothing is received, measured or sent any more, after at most 10 s. */
    public suspend fun stop() {
        end(Ending.Stop)
    }

    /** The system closes the app: as [stop], but what waits for upload goes on waiting (FDS-2.5). */
    public suspend fun interrupt() {
        end(Ending.Interrupted)
    }

    /** Stops one [binding]; with the last one the session stops. */
    public suspend fun stop(binding: BindingId) {
        val run = life?.run ?: return
        if (!run.close(binding)) stop()
    }

    /** *Close* on the error. */
    public fun close() {
        val now = state.value
        if (now is SessionState.Error) mutableState.compareAndSet(now, SessionState.Idle())
    }

    private suspend fun end(reason: Ending) {
        life?.let {
            it.ending.complete(reason)
            it.isOver.await()
        }
    }

    private suspend fun live(life: Life) {
        val session = life.session
        services.diagnostics.reset()
        mutableLinks.value = emptyMap()
        val parts = SupervisorJob(coroutineContext.job)
        val faults = CoroutineExceptionHandler { _, fault -> life.ending.complete(Ending.Failed(fault.toError())) }
        var reason =
            attempt {
                val run = open(life)
                life.run = run
                val partScope = CoroutineScope(coroutineContext + parts + faults)
                run.open(partScope)
                partScope.launch {
                    run.isUseful.await()
                    mutableState.compareAndSet(SessionState.Starting(session), SessionState.Running(session))
                }
                life.ending.await()
            }
        if (reason !is Ending.Failed) mutableState.value = SessionState.Stopping(session)
        var notSent = 0
        // When this fails the session keeps no end, so that the next start settles and closes it (FDS-2.5)
        val closing =
            attempt {
                notSent = life.run?.close(reason) ?: 0
                parts.cancelAndJoin()
                storing { services.stores.sessions.end(session.id, services.clock.now(), reason.end()) }
                reason
            }
        parts.cancelAndJoin()
        if (reason !is Ending.Failed) reason = closing
        finish(life, reason, notSent)
    }

    private suspend fun open(life: Life): SessionRun {
        val stores = services.stores
        storing { stores.sessions.start(life.session) }
        services.uploads.sessionStarted()
        val gateways = GatewayRegistry(storing { stores.measurements.gateways() })
        val session = life.session.id
        val track = TrackStore(session, stores.fixes) { mutableEvents.tryEmit(SessionEvent.Moved(session, it)) }
        val pipeline = MeasurementPipeline(life.session, services, track, gateways) { mutableEvents.tryEmit(it) }
        return SessionRun(life.bindings, pipeline, track, services, mutableLinks, life.ending)
    }

    private suspend fun finish(
        life: Life,
        reason: Ending,
        notSent: Int,
    ) {
        if (reason is Ending.Failed) services.diagnostics.record(EventType.SESSION_FAILED, reason.error.text())
        this.life = null
        mutableState.value =
            when (reason) {
                is Ending.Failed -> SessionState.Error(life.session, reason.error)
                Ending.Interrupted -> SessionState.Idle()
                Ending.Stop -> SessionState.Idle(StopSummary(life.session.id, notSent))
            }
        life.isOver.complete(Unit)
    }

    /** A fault of the database ends the session with an error; it never leaves it half open. */
    private suspend fun attempt(block: suspend () -> Ending): Ending =
        try {
            block()
        } catch (e: StorageFailure) {
            Ending.Failed(e.toError())
        }

    private companion object {
        const val EVENTS = 1000
    }
}

private fun Throwable.toError(): SessionError {
    val text = Redaction.json(message ?: toString())
    return if (this is StorageFailure) SessionError.Storage(text) else SessionError.Internal(text)
}

private fun Ending.end() =
    when (this) {
        Ending.Stop -> SessionEnd.STOP
        Ending.Interrupted -> SessionEnd.INTERRUPTED
        is Ending.Failed -> SessionEnd.ERROR
    }
