// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
import android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.ui.SessionStatus
import nl.pe1mew.thingsmapper.ui.sessionStatus

/**
 * Keeps the app at work while a session runs and the phone is in a pocket (FDS-2.3, TDS-9.1). It does nothing itself:
 * it shows the state of the session, and goes when the session has ended.
 */
internal class MappingService : Service() {
    private val scope: CoroutineScope = MainScope()
    private val wakeLock by lazy {
        getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "thingsmapper:session")
            .apply { setReferenceCounted(false) }
    }
    private var isServing = false

    /** Of the last call to Android; null before the first. */
    private var type: Int? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        // Android ends an app that waits longer than 5 s with this, whatever else happens
        val mapper = (application as ThingsMapperApplication).mapper
        show(null)
        if (mapper == null) {
            leave()
        } else if (!isServing) {
            isServing = true
            scope.launch { serve(mapper) }
        }
        // After the end of the process the session is over, and the next start of the app tells so (FDS-2.5)
        return START_NOT_STICKY
    }

    private suspend fun serve(mapper: Mapper) {
        // The user has pressed Stop; without a time limit, because a session has none
        @Suppress("WakelockTimeout")
        wakeLock.acquire()
        val statuses = mapper.sessionStatus().flowOn(Dispatchers.Default)
        // A session that starts again right after the end of the last one keeps the service
        do {
            statuses.first {
                if (it != null) show(it)
                it == null
            }
        } while (statuses.first() != null)
        isServing = false
        leave()
    }

    private fun show(status: SessionStatus?) {
        val notification = SessionNotification.of(this, status)
        val wanted = type(usesPosition = status?.usesPosition ?: true)
        if (wanted == type) {
            getSystemService(NotificationManager::class.java).notify(SessionNotification.ID, notification)
        } else {
            type = wanted
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(SessionNotification.ID, notification, wanted)
            } else {
                startForeground(SessionNotification.ID, notification)
            }
        }
    }

    /** Android refuses the first type to an app that may not use the location. */
    @SuppressLint("InlinedApi") // Before Android 10 they are only compared, never given to Android
    private fun type(usesPosition: Boolean): Int {
        val canLocate = checkSelfPermission(ACCESS_FINE_LOCATION) == PERMISSION_GRANTED
        return if (usesPosition && canLocate) {
            FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        }
    }

    private fun leave() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        type = null
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        wakeLock.release()
        super.onDestroy()
    }
}
