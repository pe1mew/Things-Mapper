// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.maptrial

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.map.MapState
import java.io.File

private const val EVERY_MS = 1000L
private const val NANOS_PER_MS = 1_000_000L
private const val MS_PER_SECOND = 1000
private const val KMH = 3.6
private const val FULL_CIRCLE = 360.0

/** A real drive with the receiver of the phone, to see the map turn (TC-MA-19). */
@Composable
fun Drive(trial: Trial) {
    val context = LocalContext.current
    val state = trial.state
    var isAllowed by remember {
        mutableStateOf(
            context.checkSelfPermission(ACCESS_FINE_LOCATION) == PERMISSION_GRANTED,
        )
    }
    var turns by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("Waiting for a position") }
    val question = rememberLauncherForActivityResult(RequestPermission()) { isAllowed = it }
    LaunchedEffect(Unit) { if (!isAllowed) question.launch(ACCESS_FINE_LOCATION) }
    LaunchedEffect(turns) { state.following.turns = turns }
    DisposableEffect(isAllowed) {
        val log = DriveLog(context)
        val receiver =
            Receiver {
                trial.arrive(it.toFix())
                log.write(it, state)
                status = "%.0f km/h, accurate to %.0f m".format(it.speed * KMH, it.accuracy)
            }
        if (isAllowed) receiver.start(context)
        onDispose { receiver.stop(context) }
    }
    Column(Modifier.safeDrawingPadding().background(Color.White)) {
        BasicText(if (isAllowed) status else "Needs the permission for the location", Modifier.padding(12.dp))
        if (!state.following.isOn) {
            BasicText(
                "The map does NOT follow you: tap the round button",
                Modifier.background(Color.Yellow).padding(12.dp),
            )
        }
        val change = Modifier.clickable { turns = !turns }.padding(horizontal = 12.dp, vertical = 20.dp)
        BasicText(if (turns) "Map turns: ON (tap to change)" else "Map turns: OFF (tap to change)", change)
    }
    Controls(state)
}

private fun Location.toFix() =
    Fix(
        EpochNanos(time * NANOS_PER_MS),
        latitude,
        longitude,
        PositionLabel.GPS,
        accuracyM = accuracy.toDouble(),
        bearing = bearing.toDouble().takeIf { hasBearing() },
        speed = speed.toDouble().takeIf { hasSpeed() },
    )

/** Not a lambda: Android 10 and older call the other functions too. */
private class Receiver(
    private val arrive: (Location) -> Unit,
) : LocationListener {
    @SuppressLint("MissingPermission")
    fun start(context: Context) {
        val manager = context.getSystemService(LocationManager::class.java)
        if (LocationManager.GPS_PROVIDER !in manager.allProviders) return
        manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, EVERY_MS, 0f, this)
    }

    fun stop(context: Context) = context.getSystemService(LocationManager::class.java).removeUpdates(this)

    override fun onLocationChanged(location: Location) = arrive(location)

    override fun onProviderEnabled(provider: String) = Unit

    override fun onProviderDisabled(provider: String) = Unit

    @Deprecated("Android 10 and older call it")
    override fun onStatusChanged(
        provider: String?,
        status: Int,
        extras: Bundle?,
    ) = Unit
}

/** Speed and directions, to judge from which angle on the map should turn. No places. */
private class DriveLog(
    context: Context,
) {
    private val start = System.currentTimeMillis()
    private val file = File(context.getExternalFilesDir(null), "drive-$start.csv")

    fun write(
        at: Location,
        state: MapState,
    ) {
        if (!file.exists()) file.writeText("seconds,speed,bearing,accuracy,up,turns,follows\n")
        val seconds = (at.time - start) / MS_PER_SECOND
        val up = (0.0 - state.camera.rotationDeg).mod(FULL_CIRCLE)
        val bearing = if (at.hasBearing()) at.bearing.toString() else ""
        val switches = "${state.following.turns},${state.following.isOn}"
        file.appendText("$seconds,${at.speed},$bearing,${at.accuracy},$up,$switches\n")
    }
}
