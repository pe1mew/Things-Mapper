// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlin.jvm.JvmInline
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/** The moment since when something is wrong, on the clock that never jumps. */
@JvmInline
public value class Since(
    public val nanos: Long,
)

/** What goes wrong in the session that runs, and lasts so long that the user has to know (FDS-11). */
public data class SessionAlerts(
    /** There is no connection to a network server. */
    val linkDown: Since? = null,
    /** Why there is none, told at once; the app keeps trying, because the clock may be wrong (FDS-3.1). */
    val certificate: LinkError.Certificate? = null,
    /** Nothing was heard since. */
    val silent: Since? = null,
    /** The session needs the position of the app, and there is none. */
    val noPosition: Since? = null,
    /** Messages arrive and cannot be read: the profile has the wrong type (FDS-3.4). */
    val isUnreadable: Boolean = false,
)

/** Watches a session for what the user would not notice in time while driving. It ends with the session. */
@OptIn(ExperimentalCoroutinesApi::class)
public class AlertWatch internal constructor(
    sessions: SessionController,
    last: Flow<LastPacket?>,
    profile: Flow<Profile?>,
    private val position: CurrentPosition,
    private val tools: AlertTools,
) {
    private val mutableState = MutableStateFlow(SessionAlerts())
    public val state: StateFlow<SessionAlerts> = mutableState.asStateFlow()

    private val running = sessions.state.map { it.running }.distinctUntilChanged()

    private val linkDown =
        combine(running, sessions.links) { session, links ->
            session.takeIf { links.values.none { it == LinkState.Connected } }
        }.lasting(LINK_DOWN)

    /** Stays while the link tries again, or it would blink. */
    private val certificate =
        combine(running, sessions.links, ::Pair)
            .scan(null as LinkError?) { before, (session, links) ->
                val failed = links.values.filterIsInstance<LinkState.Backoff>().firstOrNull()
                val isFine = session == null || links.isEmpty() || links.values.any { it == LinkState.Connected }
                if (isFine) null else failed?.error ?: before
            }.map { it as? LinkError.Certificate }

    private val silent =
        combine(running, last) { session, packet ->
            // Every packet of this session begins it anew
            session?.let { it to packet?.takeIf { heard -> heard.measurement.sessionId == it }?.arrivedAt }
        }.lasting(SILENT)

    private val noPosition =
        combine(running, profile, position.state) { session, active, now ->
            session.takeIf { active?.usesAppPosition != false && now !is PositionState.Current }
        }.lasting(NO_POSITION) { lastFixAt() }

    private val isUnreadable =
        combine(running, tools.diagnostics.counters) { session, counters ->
            session != null && counters.parseErrorsInARow >= UNREADABLE
        }

    init {
        tools.scope.launch {
            combine(linkDown, certificate, silent, noPosition, isUnreadable, ::SessionAlerts)
                .collect { mutableState.value = it }
        }
    }

    /** How long it has been going on. */
    public fun lasting(since: Since): Duration = (tools.clock.monotonicNanos() - since.nanos).nanoseconds

    /** The position is gone since the last fix, not since that fix became too old. */
    private fun lastFixAt(): Long? =
        (position.state.value as? PositionState.Stale)?.let {
            tools.clock.monotonicNanos() - (position.now() - it.fix.time).inWholeNanoseconds
        }

    /** From when the cause is there, once that is [threshold] ago; every other cause begins anew. */
    private fun <T : Any> Flow<T?>.lasting(
        threshold: Duration,
        begin: (T) -> Long? = { null },
    ): Flow<Since?> =
        distinctUntilChanged()
            .transformLatest { cause ->
                emit(null)
                if (cause != null) {
                    val since = Since(begin(cause) ?: tools.clock.monotonicNanos())
                    delay(threshold - lasting(since))
                    emit(since)
                }
            }.distinctUntilChanged()

    private companion object {
        val LINK_DOWN = 30.seconds
        val NO_POSITION = 30.seconds
        val SILENT = 5.minutes

        /** So many messages in a row. */
        const val UNREADABLE = 10
    }
}

internal class AlertTools(
    val diagnostics: Diagnostics,
    val clock: Clock,
    val scope: CoroutineScope,
)

/** The session that maps now; null from *Stop* on. */
internal val SessionState.running: SessionId?
    get() =
        when (this) {
            is SessionState.Starting -> session.id
            is SessionState.Running -> session.id
            is SessionState.Idle, is SessionState.Stopping, is SessionState.Error -> null
        }
