// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.android

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.OnNmeaMessageListener
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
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

/** One fix a second of the receiver in the phone, for as long as it is started (FDS-4.1). */
internal class LocationManagerSource(
    private val context: Context,
) : PositionSource {
    private val manager = context.getSystemService(LocationManager::class.java)
    private val mutableFixes =
        MutableSharedFlow<Fix>(extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val mutableStatus = MutableStateFlow<SourceStatus>(SourceStatus.Stopped)
    private val changing = Mutex()
    private var job: Job? = null

    override val fixes: Flow<Fix> = mutableFixes.asSharedFlow()
    override val status: StateFlow<SourceStatus> = mutableStatus.asStateFlow()

    override suspend fun start(): Unit =
        changing.withLock {
            if (job == null) job = CoroutineScope(Dispatchers.Default).launch { run() }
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
            mutableStatus.value = SourceStatus.Unavailable(SourceProblem.NO_PERMISSION)
            delay(LOOK_AGAIN)
        }
        if (LocationManager.GPS_PROVIDER in manager.allProviders) {
            listen()
        } else {
            mutableStatus.value = SourceStatus.Unavailable(SourceProblem.NOT_CONNECTED)
        }
    }

    private fun isAllowed() = context.checkSelfPermission(ACCESS_FINE_LOCATION) == PERMISSION_GRANTED

    /** Everything that Android tells comes in on one thread of its own, where the height may take its time. */
    @SuppressLint("MissingPermission") // Looked at in run()
    private suspend fun listen() {
        val thread = HandlerThread("position").apply { start() }
        val handler = Handler(thread.looper)
        val listener = Listener()
        try {
            tell(manager.isProviderEnabled(LocationManager.GPS_PROVIDER))
            manager.registerGnssStatusCallback(listener.satellites, handler)
            manager.addNmeaListener(listener.sentences, handler)
            manager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                EACH_MS,
                0f,
                listener,
                thread.looper,
            )
            awaitCancellation()
        } finally {
            manager.removeUpdates(listener)
            manager.removeNmeaListener(listener.sentences)
            manager.unregisterGnssStatusCallback(listener.satellites)
            thread.quitSafely()
        }
    }

    private fun tell(isOn: Boolean) {
        mutableStatus.value =
            if (isOn) SourceStatus.Running else SourceStatus.Unavailable(SourceProblem.SWITCHED_OFF)
    }

    private inner class Listener : LocationListener {
        private val height = PhoneHeight(context)
        private var used: Int? = null

        val satellites =
            object : GnssStatus.Callback() {
                override fun onSatelliteStatusChanged(status: GnssStatus) {
                    used = (0 until status.satelliteCount).count(status::usedInFix)
                }

                override fun onStopped() {
                    used = null
                }
            }

        val sentences = OnNmeaMessageListener { sentence, _ -> height.read(sentence) }

        override fun onLocationChanged(location: Location) {
            mutableFixes.tryEmit(location.toFix(height.of(location), used))
        }

        override fun onProviderEnabled(provider: String) = tell(isOn = true)

        override fun onProviderDisabled(provider: String) = tell(isOn = false)

        // Without it the app stops on Android 8 and 9, which still call it
        @Deprecated("Android 10 and later never call it")
        override fun onStatusChanged(
            provider: String,
            status: Int,
            extras: Bundle?,
        ) {
            // Its answers are in the satellites and the fixes
        }
    }

    private companion object {
        val LOOK_AGAIN = 1.seconds
        const val EACH_MS = 1000L
    }
}
