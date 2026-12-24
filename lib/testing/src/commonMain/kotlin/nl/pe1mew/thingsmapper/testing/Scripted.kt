// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.TestCoroutineScheduler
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The virtual time of a test as a clock; [offset] is how far the wall clock is off. */
@OptIn(ExperimentalCoroutinesApi::class)
public class VirtualClock(
    private val scheduler: TestCoroutineScheduler,
    public var offset: Duration = Duration.ZERO,
) : Clock {
    /** What a perfect clock shows. */
    public val time: EpochNanos get() = EXAMPLE_START + scheduler.currentTime.milliseconds

    override fun now(): EpochNanos = time + offset

    override fun monotonicNanos(): Long = scheduler.currentTime.milliseconds.inWholeNanoseconds
}

/** A link on which only that happens what the test does. */
public class ScriptedLink(
    /** The state it goes to at [connect]; null leaves it at *Connecting*. */
    private val atConnect: LinkState? = LinkState.Connected,
) : LinkPort {
    private val arrived = Channel<RawMessage>(Channel.UNLIMITED)

    override val state: MutableStateFlow<LinkState> = MutableStateFlow(LinkState.Disconnected)
    override val messages: Flow<RawMessage> = arrived.receiveAsFlow()

    /** Runs at [disconnect]: a test can make it wait. */
    public var beforeDisconnect: suspend () -> Unit = {}
    public var config: LinkConfig? = null
        private set

    override suspend fun connect(
        config: LinkConfig,
        secret: Secret,
    ) {
        this.config = config
        state.value = atConnect ?: LinkState.Connecting
    }

    public fun deliver(message: RawMessage) {
        check(arrived.trySend(message).isSuccess) { "the link is closed" }
    }

    override suspend fun disconnect() {
        beforeDisconnect()
        arrived.close()
        state.value = LinkState.Disconnected
    }
}

public class ScriptedPositionSource : PositionSource {
    override val fixes: MutableSharedFlow<Fix> = MutableSharedFlow(extraBufferCapacity = Int.MAX_VALUE)
    override val status: MutableStateFlow<SourceStatus> = MutableStateFlow(SourceStatus.Stopped)

    /** What it becomes at [start]. */
    public var atStart: SourceStatus = SourceStatus.Running

    /** How often it was started. */
    public var starts: Int = 0
        private set

    override suspend fun start() {
        starts++
        status.value = atStart
    }

    override suspend fun stop() {
        status.value = SourceStatus.Stopped
    }
}
