// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.android

import android.annotation.SuppressLint
import android.content.Context
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.awaitCancellation
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.phone.position.PhoneHeight
import nl.pe1mew.thingsmapper.phone.position.PhoneSource
import nl.pe1mew.thingsmapper.phone.position.toFix

/** One fix a second of the receiver in the phone, for as long as it is started (FDS-4.1). */
internal class LocationManagerSource(
    context: Context,
) : PhoneSource(context) {
    private val manager = context.getSystemService(LocationManager::class.java)

    @SuppressLint("MissingPermission") // Looked at before
    override suspend fun listen(looper: Looper) {
        if (LocationManager.GPS_PROVIDER !in manager.allProviders) return tell(SourceProblem.NOT_CONNECTED)
        val handler = Handler(looper)
        val height = PhoneHeight(context)
        val listener = Listener(height)
        try {
            tell(isOn = manager.isProviderEnabled(LocationManager.GPS_PROVIDER))
            manager.registerGnssStatusCallback(listener.satellites, handler)
            height.start(handler)
            manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, EACH_MS, 0f, listener, looper)
            awaitCancellation()
        } finally {
            manager.removeUpdates(listener)
            height.stop()
            manager.unregisterGnssStatusCallback(listener.satellites)
        }
    }

    private fun tell(isOn: Boolean) = tell(SourceProblem.SWITCHED_OFF.takeUnless { isOn })

    private inner class Listener(
        private val height: PhoneHeight,
    ) : LocationListener {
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

        override fun onLocationChanged(location: Location) =
            emit(location.toFix(PositionLabel.GPS, height.of(location), used))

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
        const val EACH_MS = 1000L
    }
}
