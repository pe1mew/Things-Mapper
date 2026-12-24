// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** What a worker is told to do between two steps. */
internal enum class Order {
    /** Start no new request. */
    HALT,

    /** Give up the requests without an answer; their items wait again. */
    BREAK_OFF,
    GO_ON,

    /** Try now, as if nothing had gone wrong before. */
    FORGIVE,
}

/**
 * Sends the queue of one target (FDS-10.2). It is an actor: all state belongs to the coroutine that
 * runs [run]; the requests run beside it and hand their answers back to it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TargetWorker(
    private val target: TargetId,
    private val services: UploadServices,
    private val rules: UploadRules,
) {
    private sealed interface Event {
        /** Time has passed, or the network or a setting has changed. */
        data object Look : Event

        data object NewItems : Event

        data object SessionStarted : Event

        class Answered(
            val item: OutboxItem,
            val answer: HttpAnswer,
        ) : Event

        class Ordered(
            val order: Order,
            val done: CompletableDeferred<Unit>,
        ) : Event
    }

    private val outbox = services.stores.outbox
    private val maker = RequestMaker(services.stores, rules)
    private val events = Channel<Event>(Channel.UNLIMITED)
    private val isOver = CompletableDeferred<Unit>()
    private lateinit var health: TargetHealth
    private lateinit var desk: AnswerDesk
    private var isHalted = false
    private var hadNetwork = false

    /** The next item is the first one of a session. */
    private var isFirstToCome = false
    private val mutableStatus = MutableStateFlow(UploadStatus(TargetState(target)))

    val status: StateFlow<UploadStatus> = mutableStatus.asStateFlow()
    val requests = RequestsUnderWay()

    fun wake() {
        events.trySend(Event.NewItems)
    }

    fun sessionStarted() {
        events.trySend(Event.SessionStarted)
    }

    /** Returns when it is done, or when the worker is no more. */
    suspend fun order(order: Order) {
        val done = CompletableDeferred<Unit>()
        events.trySend(Event.Ordered(order, done))
        select {
            done.onAwait {}
            isOver.onAwait {}
        }
    }

    suspend fun run() {
        try {
            coroutineScope {
                health = TargetHealth(services.targets.firstState(target), services.clock)
                desk = AnswerDesk(health, services, maker)
                hadNetwork = services.hasNetwork(rules)
                launch { services.network(rules).collect { events.trySend(Event.Look) } }
                while (true) {
                    val wait = guarded { sendDue(this) } ?: AFTER_FAULT
                    val event =
                        select {
                            events.onReceive { it }
                            if (wait.isFinite()) onTimeout(wait) { Event.Look }
                        }
                    guarded { handle(event) }
                }
            }
        } finally {
            isOver.complete(Unit)
        }
    }

    private suspend fun handle(event: Event) {
        health.pass(hadNetwork)
        val hasNetwork = services.hasNetwork(rules)
        val isBack = hasNetwork && !hadNetwork
        hadNetwork = hasNetwork
        if (isBack) health.networkIsBack()
        when (event) {
            Event.Look -> {}

            Event.SessionStarted -> {
                isFirstToCome = true
            }

            is Event.Ordered -> {
                obey(event)
            }

            is Event.Answered -> {
                requests.find(event.item)?.let { take(it, event.answer) }
            }

            Event.NewItems -> {
                if (isFirstToCome) health.allowProbe()
                isFirstToCome = false
            }
        }
        if (isBack && !health.isPaused) storing { outbox.hasten(target) }
    }

    private suspend fun take(
        sent: RequestsUnderWay.Sent,
        answer: HttpAnswer,
    ) {
        try {
            desk.settle(sent, answer, hadNetwork)
        } finally {
            requests.remove(sent)
        }
    }

    private suspend fun obey(event: Event.Ordered) {
        try {
            when (event.order) {
                Order.HALT -> {
                    isHalted = true
                }

                Order.BREAK_OFF -> {
                    requests.giveUp().forEach { desk.putBack(it) }
                }

                Order.GO_ON -> {
                    isHalted = false
                }

                Order.FORGIVE -> {
                    health.forgive()
                    storing { services.targets.save(health.state) }
                    storing { outbox.hasten(target) }
                }
            }
        } finally {
            event.done.complete(Unit)
        }
    }

    /** Starts what may go now; returns how long nothing else has to be done. */
    private suspend fun sendDue(scope: CoroutineScope): Duration {
        desk.flush()
        val waiting = storing { outbox.waiting(target) }
        mutableStatus.value = status(waiting)
        val due = waiting.nextAttemptAt?.let { it - services.clock.now() } ?: Duration.INFINITE
        val room = health.atOnce - requests.size
        val isOpen = !isHalted && hadNetwork && rules.isOn(target) && room > 0
        val config = if (isOpen && due.isFinite()) rules.config(target) else null
        val wait = maxOf(due, health.untilAllowed())
        return when {
            config == null -> {
                Duration.INFINITE
            }

            // Only a clock that was put back leaves an attempt that far ahead
            due > LONGEST_WAIT -> {
                storing { outbox.hasten(target) }
                Duration.ZERO
            }

            wait > Duration.ZERO -> {
                wait
            }

            else -> {
                if (health.isPaused) {
                    health.probing()
                    storing { services.targets.save(health.state) }
                }
                storing { outbox.nextBatch(target, room) }.forEach { send(it, config, scope) }
                Duration.ZERO
            }
        }
    }

    private suspend fun send(
        item: OutboxItem,
        config: TargetConfig,
        scope: CoroutineScope,
    ) {
        when (val prepared = storing { maker.prepare(item, config) }) {
            is Prepared.Settled -> {
                desk.save(prepared.item)
            }

            is Prepared.Request -> {
                health.time.startOf(item)
                val job = scope.launch { events.send(Event.Answered(item, services.http.send(prepared.request))) }
                requests.add(RequestsUnderWay.Sent(item, prepared, job))
            }
        }
    }

    private fun status(waiting: Waiting): UploadStatus {
        val next = waiting.nextAttemptAt?.let { maxOf(it, services.clock.now() + health.untilAllowed()) }
        val waits = requests.size == 0 && next != null && next > services.clock.now()
        val network = services.network(rules.isWifiOnly)
        val activity =
            when {
                !rules.isOn(target) -> UploadActivity.OFF
                health.isPaused -> UploadActivity.PAUSED
                waiting.items == 0 -> UploadActivity.IDLE
                network == UploadNetwork.NOT_WIFI -> UploadActivity.WAITING_FOR_WIFI
                network == UploadNetwork.NONE -> UploadActivity.WAITING_FOR_NETWORK
                health.isHeld || waits -> UploadActivity.RETRYING
                else -> UploadActivity.SENDING
            }
        return UploadStatus(health.state, activity, waiting.items, next)
    }
}

private val AFTER_FAULT = 1.minutes

private suspend fun TargetStateStore.firstState(target: TargetId): TargetState {
    var state = guarded { storing { state(target) } }
    while (state == null) {
        delay(AFTER_FAULT)
        state = guarded { storing { state(target) } }
    }
    return state
}

/** Null when the database refuses: a session that writes to it ends with an error, the uploads only wait. */
private inline fun <T : Any> guarded(block: () -> T): T? =
    try {
        block()
    } catch (_: StorageFailure) {
        null
    }
