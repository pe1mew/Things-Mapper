// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.fused

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.phone.position.PhoneHeight
import nl.pe1mew.thingsmapper.phone.position.PhoneSource
import nl.pe1mew.thingsmapper.phone.position.toFix
import kotlin.time.Duration.Companion.seconds

/** One fix a second of Google Play services, for as long as it is started (FDS-4.1). */
internal class FusedSource(
    context: Context,
) : PhoneSource(context) {
    private val manager = context.getSystemService(LocationManager::class.java)
    private val client = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission") // Looked at before
    override suspend fun listen(looper: Looper) {
        val height = PhoneHeight(context)
        val callback =
            object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    result.locations.forEach { emit(it.toFix(PositionLabel.FUSED, height.of(it))) }
                }
            }
        try {
            height.start(Handler(looper))
            while (!request(callback, looper)) {
                tell(SourceProblem.NO_SERVICE)
                delay(ASK_AGAIN)
            }
            // The service says nothing of its own when the user switches the location off
            while (true) {
                tell(SourceProblem.SWITCHED_OFF.takeUnless { isOn() })
                delay(LOOK_AGAIN)
            }
        } finally {
            client.removeLocationUpdates(callback)
            height.stop()
        }
    }

    /** False on a phone without Google Play services, or with a version of them that is too old. */
    @SuppressLint("MissingPermission") // Looked at before
    private suspend fun request(
        callback: LocationCallback,
        looper: Looper,
    ): Boolean {
        val isAccepted = CompletableDeferred<Boolean>()
        client
            .requestLocationUpdates(
                LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, EACH_MS).build(),
                callback,
                looper,
            ).addOnCompleteListener { isAccepted.complete(it.isSuccessful) }
        return isAccepted.await()
    }

    private fun isOn() =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.isLocationEnabled
        } else {
            manager.getProviders(true).any { it != LocationManager.PASSIVE_PROVIDER }
        }

    private companion object {
        const val EACH_MS = 1000L
        val ASK_AGAIN = 30.seconds
        val LOOK_AGAIN = 2.seconds
    }
}
