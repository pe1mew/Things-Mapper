// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

/** The state machine of FDS §5.2 on top of a [transport]: tries again after every failure that may pass. */
public class ReconnectingLink(
    private val transport: LinkTransport,
    private val clock: Clock,
    private val random: Random = Random.Default,
) : LinkPort {
    private val mutableState = MutableStateFlow<LinkState>(LinkState.Disconnected)

    /** Null until it is known what to listen to. */
    private val topics = MutableStateFlow<Set<String>?>(null)

    /** Whoever collects it puts the messages in a queue with a limit, and never waits (FDS-5.1). */
    private val arrived = Channel<RawMessage>(Channel.UNLIMITED)
    private val isStopped = CompletableDeferred<Unit>()

    /** Held while it is connected or tries to be. */
    private val running = Mutex()

    override val state: StateFlow<LinkState> = mutableState.asStateFlow()
    override val messages: Flow<RawMessage> = arrived.receiveAsFlow()

    override suspend fun connect(
        config: LinkConfig,
        secret: Secret,
    ) {
        running.withLock {
            if (isStopped.isCompleted) return
            // Not when they have changed since the configuration was made
            topics.compareAndSet(null, config.topics.toSet())
            coroutineScope {
                val connected = launch { keepConnected(config, secret) }
                val stopping =
                    launch {
                        isStopped.await()
                        connected.cancel()
                    }
                connected.join()
                stopping.cancel()
            }
        }
    }

    override fun changeTopics(topics: List<String>) {
        this.topics.value = topics.toSet()
    }

    override suspend fun disconnect() {
        isStopped.complete(Unit)
        running.withLock {
            arrived.close()
            mutableState.value = LinkState.Disconnected
        }
    }

    private suspend fun keepConnected(
        config: LinkConfig,
        secret: Secret,
    ) {
        if (!config.tls && !config.insecureAcknowledged) {
            mutableState.value = LinkState.Failed(LinkError.PlaintextNotAcknowledged)
            return
        }
        var attempt = 0
        while (true) {
            mutableState.value = LinkState.Connecting
            val connection = Connection()
            when (val error = connection.live(config, secret)) {
                is LinkError.Terminal -> {
                    mutableState.value = LinkState.Failed(error)
                    return
                }

                is LinkError.Transient -> {
                    attempt = if (connection.lasted() >= STABLE) 1 else attempt + 1
                    mutableState.value = LinkState.Backoff(error, attempt)
                    delay(pause(attempt))
                }
            }
        }
    }

    /** 1, 2, 4 … 60 s, a little more or less, so that not all phones come back in the same second. */
    private fun pause(attempt: Int): Duration {
        val doubled = FIRST_PAUSE * (1 shl (attempt - 1).coerceAtMost(DOUBLINGS))
        return minOf(doubled, LONGEST_PAUSE) * random.nextDouble(1 - JITTER, 1 + JITTER)
    }

    /** One attempt, from the first contact to the loss. */
    private inner class Connection {
        private var since: Long? = null

        fun lasted(): Duration = since?.let { (clock.monotonicNanos() - it).nanoseconds } ?: Duration.ZERO

        suspend fun live(
            config: LinkConfig,
            secret: Secret,
        ): LinkError =
            try {
                val open = transport.open(config, secret) { arrived.trySend(it) }
                try {
                    serve(open)
                } finally {
                    withContext(NonCancellable) { open.close() }
                }
            } catch (e: LinkFailure) {
                e.error
            }

        private suspend fun serve(open: LinkConnection): LinkError =
            coroutineScope {
                val loss = async { open.awaitLoss() }
                mutableState.value = LinkState.Subscribing
                // A refusal ends this scope and so the attempt
                val following = launch { followTopics(open) }
                loss.await().also { following.cancel() }
            }

        private suspend fun followTopics(open: LinkConnection) {
            var before = emptySet<String>()
            topics.filterNotNull().collect { now ->
                // The new ones first: an uplink that comes twice is recognised (FDS-3.5), a missed one is lost
                (now - before).takeIf { it.isNotEmpty() }?.let { open.subscribe(it) }
                (before - now).takeIf { it.isNotEmpty() }?.let { open.unsubscribe(it) }
                before = now
                if (since == null) since = clock.monotonicNanos()
                mutableState.value = LinkState.Connected
            }
        }
    }

    private companion object {
        val FIRST_PAUSE = 1.seconds
        val LONGEST_PAUSE = 60.seconds
        const val DOUBLINGS = 6
        const val JITTER = 0.2

        /** A server that takes the login and closes at once is not asked every second. */
        val STABLE = 5.seconds
    }
}
