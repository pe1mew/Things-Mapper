// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.concurrent.Volatile
import kotlin.time.Duration

/** What the uploads use and do not own. */
public class UploadServices(
    public val stores: SessionStores,
    public val targets: TargetStateStore,
    public val http: HttpPort,
    public val connectivity: Connectivity,
    public val diagnostics: Diagnostics,
    public val clock: Clock,
) {
    /** What the uploads may do with the network as it is now (FDS-10.2, *Wi-Fi only*). */
    internal fun network(isWifiOnly: Boolean): UploadNetwork {
        val now = connectivity.network.value
        return when {
            !now.online -> UploadNetwork.NONE
            isWifiOnly && now.kind != NetworkKind.WIFI && now.kind != NetworkKind.WIRED -> UploadNetwork.NOT_WIFI
            else -> UploadNetwork.USABLE
        }
    }

    internal fun hasNetwork(rules: UploadRules) = network(rules.isWifiOnly) == UploadNetwork.USABLE

    internal fun network(rules: UploadRules): Flow<UploadNetwork> =
        combine(connectivity.network, rules.wifiOnly) { _, isWifiOnly -> network(isWifiOnly) }.distinctUntilChanged()
}

internal enum class UploadNetwork { USABLE, NOT_WIFI, NONE }

/** What the Upload indicator says of a target (FDS-9.1). */
public enum class UploadActivity {
    /** Switched off, or not in this build. */
    OFF,

    /** Nothing waits. */
    IDLE,
    SENDING,
    RETRYING,
    WAITING_FOR_NETWORK,
    WAITING_FOR_WIFI,
    PAUSED,
}

public data class UploadStatus(
    val state: TargetState,
    val activity: UploadActivity = UploadActivity.OFF,
    /** Items that wait or are under way. */
    val waiting: Int = 0,
    val nextAttemptAt: EpochNanos? = null,
)

/**
 * Sends what waits, as long as the app is open: a worker for each target of the build (FDS-10.2). They
 * start with [start], after [SessionRecovery], and live in [scope]. A stopped session leaves nothing
 * that waits, so they have something to do only while a session runs, after an interruption and after
 * *Upload again*.
 */
public class UploadWorkers(
    private val services: UploadServices,
    rules: UploadRules,
    private val scope: CoroutineScope,
) : UploadControl {
    private val workers = rules.targets.associateWith { TargetWorker(it, services, rules) }
    private val pausing = Mutex()

    @Volatile
    private var isStarted = false

    /** Of each target of this build. */
    public val status: Map<TargetId, StateFlow<UploadStatus>> = workers.mapValues { it.value.status }

    public fun start() {
        isStarted = true
        workers.values.forEach { scope.launch { it.run() } }
    }

    override fun wake() {
        workers.values.forEach { it.wake() }
    }

    override fun sessionStarted() {
        workers.values.forEach { it.sessionStarted() }
    }

    override suspend fun <T> pause(
        limit: Duration,
        block: suspend () -> T,
    ): T {
        if (!isStarted) return block()
        return pausing.withLock {
            try {
                withTimeoutOrNull(limit) {
                    workers.values.forEach { it.order(Order.HALT) }
                    workers.values.forEach { it.requests.awaitNone() }
                }
                workers.values.forEach { it.order(Order.BREAK_OFF) }
                services.http.release()
                block()
            } finally {
                withContext(NonCancellable) { workers.values.forEach { it.order(Order.GO_ON) } }
            }
        }
    }

    /** The user asks for an attempt now, or has changed where the target is; it ends a pause (FDS-10.2). */
    public suspend fun retryNow(target: TargetId) {
        if (isStarted) workers[target]?.order(Order.FORGIVE)
    }
}
