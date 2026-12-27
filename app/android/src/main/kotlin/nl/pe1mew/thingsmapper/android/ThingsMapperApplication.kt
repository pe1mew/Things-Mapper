// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.cuePackets
import nl.pe1mew.thingsmapper.ui.Shell
import nl.pe1mew.thingsmapper.ui.StartFailure
import nl.pe1mew.thingsmapper.ui.SystemParts

internal sealed interface Started {
    data object Busy : Started

    class Ready(
        val shell: Shell,
    ) : Started

    class Failed(
        val reason: StartFailure,
    ) : Started
}

/** One [Mapper] for the whole process, which the activity and the service share (TDS-9.1). */
internal class ThingsMapperApplication : Application() {
    val questions = Questions()
    val rights by lazy { AndroidRights(this, questions) }

    /** Null on a device without one. */
    val camera by lazy {
        val hasOne = packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        if (hasOne) PhoneCamera(this, questions, rights) else null
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutableStarted = MutableStateFlow<Started>(Started.Busy)
    val started: StateFlow<Started> = mutableStarted.asStateFlow()

    /** Null before it is open. */
    val mapper: Mapper? get() = (started.value as? Started.Ready)?.shell?.mapper

    override fun onCreate() {
        super.onCreate()
        SessionNotification.makeChannel(this)
        scope.launch(Dispatchers.IO) { start() }
    }

    @Suppress("TooGenericExceptionCaught") // Whatever it is, the user has to see why nothing happens
    private suspend fun start() {
        try {
            val cue = PhoneCue(this)
            val files = PhoneFiles(contentResolver, questions, PhoneSharing(this, questions, scope))
            val system = SystemParts(files = files, rights = rights, camera = camera, cue = cue)
            val shell = PhoneStart(this, system).run()
            mutableStarted.value = Started.Ready(shell)
            scope.launch { serve(shell.mapper) }
            scope.launch { shell.mapper.cuePackets(cue) }
        } catch (e: Exception) {
            Log.e("ThingsMapper", "cannot start", e)
            mutableStarted.value = Started.Failed(StartFailure.Broken(e.message ?: "$e"))
        }
    }

    /** A session begins with a press in the app, so Android allows the service then. */
    private suspend fun serve(mapper: Mapper) =
        mapper.sessions.state
            .map { it is SessionState.Starting || it is SessionState.Running }
            .distinctUntilChanged()
            .filter { it }
            .collect { startForegroundService(Intent(this, MappingService::class.java)) }

    /** *Stop* of the notification. */
    fun stopSession() {
        scope.launch { mapper?.sessions?.stop() }
    }
}
