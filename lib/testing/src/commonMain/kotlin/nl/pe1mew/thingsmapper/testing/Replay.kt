// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.LinkConfig
import nl.pe1mew.thingsmapper.core.LinkPort
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.PositionSource
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SourceStatus

/** Hands over a [recording] as if it arrived from a network server, whatever topics are asked for (TDS-4.6). */
public class ReplayLink(
    private val recording: List<RecordedMessage>,
    private val timeline: Timeline,
    private val clock: Clock,
) : LinkPort {
    private val arrived = Channel<RawMessage>(Channel.UNLIMITED)
    private val isStopped = CompletableDeferred<Unit>()

    override val state: MutableStateFlow<LinkState> = MutableStateFlow(LinkState.Disconnected)
    override val messages: Flow<RawMessage> = arrived.receiveAsFlow()

    /** Goes on until [disconnect], also when the recording is over: the network server has nothing more to say. */
    override suspend fun connect(
        config: LinkConfig,
        secret: Secret,
    ) {
        state.value = LinkState.Connected
        for (message in recording) {
            if (isStoppedBefore(timeline.due(message.time))) break
            arrived.trySend(timeline.replayed(message, clock.now()))
        }
        isStopped.await()
    }

    private suspend fun isStoppedBefore(time: EpochNanos): Boolean =
        withTimeoutOrNull(time - clock.now()) { isStopped.await() } != null

    override fun changeTopics(topics: List<String>): Unit = Unit

    override suspend fun disconnect() {
        isStopped.complete(Unit)
        arrived.close()
        state.value = LinkState.Disconnected
    }
}

/** Moves along a [track] like a receiver would (TDS-4.6); a gap in it is a time without a position. */
public class ReplayPositionSource(
    private val track: List<Fix>,
    private val timeline: Timeline,
    private val clock: Clock,
    private val scope: CoroutineScope,
) : PositionSource {
    private var running: Job? = null

    override val fixes: MutableSharedFlow<Fix> = MutableSharedFlow(extraBufferCapacity = Int.MAX_VALUE)
    override val status: MutableStateFlow<SourceStatus> = MutableStateFlow(SourceStatus.Stopped)

    override suspend fun start() {
        running?.cancelAndJoin()
        status.value = SourceStatus.Running
        running =
            scope.launch {
                // What it passed before is over: a receiver does not tell that later
                val now = clock.now()
                track.filter { timeline.due(it.time) >= now }.forEach {
                    delay(timeline.due(it.time) - clock.now())
                    fixes.tryEmit(it.copy(time = timeline.shown(it.time)))
                }
            }
    }

    override suspend fun stop() {
        running?.cancelAndJoin()
        running = null
        status.value = SourceStatus.Stopped
    }
}
