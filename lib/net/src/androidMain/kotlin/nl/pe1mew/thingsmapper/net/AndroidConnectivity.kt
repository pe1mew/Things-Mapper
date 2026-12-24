// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.pe1mew.thingsmapper.core.Connectivity
import nl.pe1mew.thingsmapper.core.NetworkKind
import nl.pe1mew.thingsmapper.core.NetworkState

/** The network that Android uses for the app (TDS-6.3); it asks the system and no host. Lives as long as the app. */
public class AndroidConnectivity(
    context: Context,
) : Connectivity {
    private val manager = context.applicationContext.getSystemService(ConnectivityManager::class.java)
    private val state = MutableStateFlow(stateOf(manager.getNetworkCapabilities(manager.activeNetwork)))

    override val network: StateFlow<NetworkState> = state.asStateFlow()

    init {
        manager.registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    state.value = stateOf(networkCapabilities)
                }

                override fun onLost(network: Network) {
                    state.value = stateOf(null)
                }
            },
        )
    }

    private companion object {
        /** A VPN has the transports of the networks below it too; mobile data among them may cost money. */
        val kinds =
            listOf(
                NetworkCapabilities.TRANSPORT_CELLULAR to NetworkKind.CELLULAR,
                NetworkCapabilities.TRANSPORT_WIFI to NetworkKind.WIFI,
                NetworkCapabilities.TRANSPORT_ETHERNET to NetworkKind.WIRED,
            )

        fun stateOf(capabilities: NetworkCapabilities?): NetworkState {
            val isOnline = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            if (!isOnline) return NetworkState(online = false, kind = null)
            val kind = kinds.firstOrNull { (transport, _) -> capabilities.hasTransport(transport) }?.second
            return NetworkState(online = true, kind ?: NetworkKind.OTHER)
        }
    }
}
