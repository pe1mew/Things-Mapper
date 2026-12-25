// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Makes measurements of the messages of a session, one after the other (FDS-5.1). It is an actor:
 * everything here belongs to the one coroutine that runs [run], except [submit].
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class MeasurementPipeline(
    private val session: Session,
    private val services: SessionServices,
    track: TrackStore,
    private val gateways: GatewayRegistry,
    private val emit: (SessionEvent) -> Unit,
) {
    private class Arrived(
        val raw: RawMessage,
        val from: ActiveBinding,
        val at: EpochNanos,
    )

    private val measurements = services.stores.measurements
    private val diagnostics = services.diagnostics
    private val fixAdded = track.added
    private val tagger = GeoTagger(track, services.clock) { services.settings().position }
    private val duplicates = Duplicates()
    private val malformed = mutableSetOf<String>()
    private val drops = DropReport(diagnostics, services.clock)

    /** Never makes a link wait: when it is full the oldest message goes, and is counted (REQ-F-045). */
    private val queue =
        Channel<Arrived>(CAPACITY, BufferOverflow.DROP_OLDEST) {
            diagnostics.count { copy(queueDepth = queueDepth - 1, dropped = dropped + 1) }
        }

    fun submit(
        from: ActiveBinding,
        raw: RawMessage,
    ) {
        diagnostics.count {
            val depth = queueDepth + 1
            copy(messages = messages + 1, queueDepth = depth, deepestQueue = maxOf(deepestQueue, depth))
        }
        val sent = queue.trySend(Arrived(raw, from, services.position.now()))
        if (sent.isFailure) diagnostics.count { copy(queueDepth = queueDepth - 1, dropped = dropped + 1) }
    }

    /** Ends when the queue is closed and empty. */
    suspend fun run() {
        var isOpen = true
        while (isOpen) {
            isOpen =
                select {
                    // First, so that a flood of messages does not hold the settling back
                    fixAdded.onReceive {
                        settle(tagger.due())
                        true
                    }
                    tagger.untilNext()?.let { time ->
                        onTimeout(time) {
                            settle(tagger.due())
                            true
                        }
                    }
                    queue.onReceiveCatching { message ->
                        // To its end also when the session closes: a message is stored or counted as dropped
                        message.getOrNull()?.let { withContext(NonCancellable) { process(it) } }
                        !message.isClosed
                    }
                }
        }
    }

    /** Processes what has arrived, as far as [limit] allows, and settles what is provisional (FDS-2.1). */
    suspend fun finish(
        worker: Job,
        limit: Duration,
    ) {
        queue.close()
        withTimeoutOrNull(limit) { worker.join() }
        worker.cancelAndJoin()
        queue.cancel()
        settle(tagger.all())
        drops.report(isLast = true)
    }

    private suspend fun process(message: Arrived) {
        diagnostics.count { copy(queueDepth = queueDepth - 1) }
        drops.report()
        val raw = message.raw
        val adapter = message.from.binding.adapter
        val profile = message.from.profile.value
        if (raw.payload.size > LARGEST) {
            val start = Redaction.json(raw.payload.decodeToString(0, SAMPLE))
            diagnostics.parseError(ParseResult.Error(ParseError.TOO_LARGE, start), raw.receivedAt)
            return
        }
        val device = adapter.deviceOf(raw)
        if (device != null && !adapter.accepts(profile, device)) {
            diagnostics.count { copy(notMapped = notMapped + 1) }
            return
        }
        diagnostics.keep(raw)
        when (val result = adapter.parse(raw, profile)) {
            is ParseResult.Error -> {
                diagnostics.parseError(result, raw.receivedAt)
            }

            is ParseResult.Ignored -> {
                diagnostics.count { copy(ignored = ignored + 1, parseErrorsInARow = 0) }
            }

            is ParseResult.Parsed -> {
                diagnostics.count { copy(parseErrorsInARow = 0) }
                report(result.malformed)
                take(result.uplink, device ?: result.uplink.device.name(), message)
            }
        }
    }

    private suspend fun take(
        uplink: ParsedUplink,
        device: String?,
        message: Arrived,
    ) {
        val from = message.from
        val placement = tagger.place(uplink, mode(from, device, uplink.nodePosition), message.at)
        placement.deliveryDelayMs?.let { diagnostics.delayed(it, MeasurementFlag.LATE in placement.flags) }
        val origin = Measurement.Origin(newId(), from.id, message.raw.receivedAt)
        val new = Measurement.of(uplink, placement, session, origin)
        val first = duplicates.firstOf(new)
        when {
            first == null -> duplicates.remember(new)
            services.settings().mergeDuplicates && merge(first, new) -> return
        }
        val measurement = if (first == null) new else new.copy(flags = new.flags + MeasurementFlag.DUPLICATE)
        store(measurement, from)
        if (placement.isProvisional) tagger.await(measurement, from, message.at)
    }

    private suspend fun store(
        measurement: Measurement,
        from: ActiveBinding,
    ) {
        val items = from.binding.outbox.finalItems(measurement, session)
        val seen = gateways.seen(measurement.receptions, measurement.time)
        storing { measurements.storeUplink(StoredUplink(measurement, seen, items)) }
        diagnostics.withheld(items)
        emit(SessionEvent.Stored(measurement))
        if (items.isNotEmpty()) services.uploads.wake()
    }

    /** False when the [first] one was sent already: then the copy stands by itself. */
    private suspend fun merge(
        first: Measurement,
        copy: Measurement,
    ): Boolean {
        // A message that was delivered twice brings nothing new
        val more = copy.receptions.filter { it !in first.receptions }
        if (more.isEmpty()) return true
        val merged = first.with(more)
        val isMerged = storing { measurements.merge(merged, gateways.seen(more, copy.time)) }
        if (isMerged) {
            duplicates.remember(merged)
            tagger.replace(merged)
            emit(SessionEvent.Changed(merged))
        }
        return isMerged
    }

    private suspend fun settle(due: List<GeoTagger.Waiting>) {
        due.forEach { waits ->
            val settled = tagger.settled(waits)
            val items =
                waits.from.binding.outbox
                    .finalItems(settled, session)
            storing { measurements.settle(settled, items) }
            diagnostics.withheld(items)
            tagger.done(settled)
            duplicates.settled(settled)
            emit(SessionEvent.Changed(settled))
            if (items.isNotEmpty()) services.uploads.wake()
        }
    }

    /** The mode of the node; an uplink may set or change it (FDS-4.6). */
    private suspend fun mode(
        from: ActiveBinding,
        device: String?,
        position: NodePosition,
    ): PositionMode {
        val known = device?.let(from.profile.value::modeOf)
        val mode = NodeMode.after(known, position)
        if (device != null && mode != null && mode != known) {
            storing { services.stores.profiles.update(from.binding.profile.id) { it.withMode(device, mode) } }
            from.profile.update { it.withMode(device, mode) }
            // The first uplink decides without a word; only a change is news
            if (known != null) emit(SessionEvent.SendsPosition(session.id, from.binding.profile.id, device))
        }
        return NodeMode.effective(mode)
    }

    /** Once for every value that a network server writes in a way the app cannot read. */
    private suspend fun report(paths: List<String>) {
        val new = paths.filter { malformed.size < MALFORMED && malformed.add(it) }
        if (new.isNotEmpty()) diagnostics.record(EventType.LEFT_OUT, new.joinToString())
    }

    private companion object {
        const val CAPACITY = 1000

        /** In bytes (TDS-10.4). */
        const val LARGEST = 64 * 1024
        const val SAMPLE = 4096
        const val MALFORMED = 100

        @OptIn(ExperimentalUuidApi::class)
        fun newId() = MeasurementId(Uuid.random().toString())
    }
}

/** Tells of dropped messages now and then, not one by one: there may be many of them. */
private class DropReport(
    private val diagnostics: Diagnostics,
    private val clock: Clock,
) {
    private var reported = 0L
    private var last: Long? = null

    suspend fun report(isLast: Boolean = false) {
        val dropped = diagnostics.counters.value.dropped
        val now = clock.monotonicNanos()
        val isTime = isLast || last?.let { (now - it).nanoseconds >= PAUSE } ?: true
        if (dropped > reported && isTime) {
            diagnostics.record(EventType.DROPPED, "${dropped - reported}")
            reported = dropped
            last = now
        }
    }

    private companion object {
        val PAUSE = 10.seconds
    }
}
