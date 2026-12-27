// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.android

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.awaitCancellation
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.phone.position.PhoneSource
import nl.pe1mew.thingsmapper.phone.position.toFix

/**
 * About where the phone is, from the Wi-Fi and the mobile network around it (FDS-4.1). A service of Google or of the
 * maker of the phone works that out, so it is asked only when the user wants that, and seldom.
 */
internal class NetworkProviderSource(
    context: Context,
) : PhoneSource(context) {
    private val manager = context.getSystemService(LocationManager::class.java)

    @SuppressLint("MissingPermission") // Looked at before
    override suspend fun listen(looper: Looper) {
        if (LocationManager.NETWORK_PROVIDER !in manager.allProviders) return tell(SourceProblem.NOT_CONNECTED)
        val listener = Listener()
        try {
            tell(isOn = manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
            manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, EACH_MS, 0f, listener, looper)
            awaitCancellation()
        } finally {
            manager.removeUpdates(listener)
        }
    }

    private fun tell(isOn: Boolean) = tell(SourceProblem.SWITCHED_OFF.takeUnless { isOn })

    private inner class Listener : LocationListener {
        override fun onLocationChanged(location: Location) = emit(location.toFix(PositionLabel.NETWORK, height = null))

        override fun onProviderEnabled(provider: String) = tell(isOn = true)

        override fun onProviderDisabled(provider: String) = tell(isOn = false)

        // Without it the app stops on Android 8 and 9, which still call it
        @Deprecated("Android 10 and later never call it")
        override fun onStatusChanged(
            provider: String,
            status: Int,
            extras: Bundle?,
        ) {
            // Nothing that the app needs
        }
    }

    private companion object {
        const val EACH_MS = 20_000L
    }
}
