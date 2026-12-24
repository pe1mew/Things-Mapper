// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import android.content.Context
import android.net.ConnectivityManager
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import nl.pe1mew.thingsmapper.core.NetworkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/** TDS-6.3, with the network that the device has at the moment of the test. */
class AndroidConnectivityTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    @Test
    fun saysWhatTheSystemSays() {
        @Suppress("DEPRECATION") // Another way to ask the same, so that the test does not repeat the code
        val expected =
            when (manager.activeNetworkInfo?.type) {
                null -> null
                ConnectivityManager.TYPE_WIFI -> NetworkKind.WIFI
                ConnectivityManager.TYPE_MOBILE -> NetworkKind.CELLULAR
                ConnectivityManager.TYPE_ETHERNET -> NetworkKind.WIRED
                else -> NetworkKind.OTHER
            }
        val connectivity = AndroidConnectivity(context)
        assertEquals(expected, connectivity.network.value.kind)
        runBlocking { withTimeout(5.seconds) { connectivity.network.first { it.online == (expected != null) } } }
    }
}
