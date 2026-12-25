// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/** What the user has chosen as the source of the position (FDS-4.1). */
internal sealed interface SourceChoice {
    data class Fixed(
        val position: FixedPosition,
    ) : SourceChoice

    data class Receiver(
        val module: String,
        val port: ReceiverPort,
    ) : SourceChoice
}

/** Null while nothing is chosen, or what is chosen is not complete. */
internal fun SettingsStore.sourceChoice(): SourceChoice? {
    fun <T> read(key: SettingKey<T>) = observe(key).value
    val source = read(ReceiverSettings.source)
    val port = read(ReceiverSettings.port)
    val lat = read(ReceiverSettings.latitude)
    val lon = read(ReceiverSettings.longitude)
    return when {
        source == ReceiverSettings.MANUAL -> {
            if (lat == null || lon == null || !FixedPosition.isValid(lat, lon)) {
                null
            } else {
                SourceChoice.Fixed(FixedPosition(lat, lon, read(ReceiverSettings.altitude)))
            }
        }

        source.isEmpty() || port.isEmpty() -> {
            null
        }

        else -> {
            SourceChoice.Receiver(source, ReceiverPort(port, read(ReceiverSettings.baud)))
        }
    }
}

/** The source of the settings: when the user chooses another one, that one takes over at once. */
internal class ChosenSource(
    private val settings: SettingsStore,
    private val scope: CoroutineScope,
    /** Null when this build has no module for it. */
    private val make: (SourceChoice) -> PositionSource?,
) : PositionSource {
    private val arrived = MutableSharedFlow<Fix>()
    private val mutableStatus = MutableStateFlow<SourceStatus>(SourceStatus.Stopped)
    private val mutableFaulty = MutableStateFlow(0L)
    private val lock = Mutex()
    private var running: Job? = null

    override val fixes: Flow<Fix> = arrived.asSharedFlow()
    override val status: StateFlow<SourceStatus> = mutableStatus.asStateFlow()
    override val faulty: StateFlow<Long> = mutableFaulty.asStateFlow()

    private val choices: Flow<SourceChoice?> =
        with(ReceiverSettings) { listOf(source, port, baud, latitude, longitude, altitude) }
            .map { settings.observe(it) }
            .merge()
            .map { settings.sourceChoice() }
            .distinctUntilChanged()

    override suspend fun start() {
        lock.withLock {
            if (running == null) running = scope.launch { follow() }
        }
    }

    override suspend fun stop() {
        lock.withLock {
            running?.cancelAndJoin()
            running = null
            mutableStatus.value = SourceStatus.Stopped
        }
    }

    private suspend fun follow() {
        var isFirst = true
        choices.collectLatest { choice ->
            // The parts of a choice are stored one by one, and a fixed position with half of its numbers is wrong
            if (!isFirst) delay(settling)
            isFirst = false
            run(choice?.let(make))
        }
    }

    private suspend fun run(source: PositionSource?) {
        if (source == null) {
            mutableStatus.value = SourceStatus.Unavailable(SourceProblem.NOT_CHOSEN)
            return
        }
        try {
            coroutineScope {
                // Listens before the source starts, or the first fix might be missed
                launch(start = CoroutineStart.UNDISPATCHED) { source.fixes.collect(arrived::emit) }
                source.start()
                launch { source.status.collect { mutableStatus.value = it } }
                launch { source.faulty.collect { mutableFaulty.value = it } }
            }
        } finally {
            withContext(NonCancellable) { source.stop() }
        }
    }

    private companion object {
        val settling = 500.milliseconds
    }
}
