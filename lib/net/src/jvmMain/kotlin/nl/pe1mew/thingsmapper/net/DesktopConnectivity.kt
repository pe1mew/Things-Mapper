// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.Connectivity
import nl.pe1mew.thingsmapper.core.NetworkKind
import nl.pe1mew.thingsmapper.core.NetworkState
import java.io.File
import java.io.IOException
import java.net.NetworkInterface
import java.net.SocketException
import kotlin.time.Duration.Companion.seconds

/**
 * The network of a Linux computer, read from the system every 10 s; it asks no host (TDS-6.3). On another
 * system it says only whether there is one: that is for development.
 */
public class DesktopConnectivity internal constructor(
    scope: CoroutineScope,
    private val root: File,
    dispatcher: CoroutineDispatcher,
) : Connectivity {
    public constructor(scope: CoroutineScope) : this(scope, File("/"), Dispatchers.IO)

    private val state = MutableStateFlow(read())
    override val network: StateFlow<NetworkState> = state.asStateFlow()

    init {
        scope.launch(dispatcher) {
            while (true) {
                delay(INTERVAL)
                state.value = read()
            }
        }
    }

    private fun read(): NetworkState {
        val kind = if (File(root, "proc/net/route").exists()) linux() else elsewhere()
        return NetworkState(online = kind != null, kind)
    }

    /** By the default route; without one, by a network that ends at this place, such as that of a car. */
    private fun linux(): NetworkKind? {
        val routes = (routes() + routes6()).filter { it.device != "lo" }.sortedBy { !it.isDefault }
        val (physical, virtual) = routes.partition { File(folder(it.device), "device").exists() }
        val inUse = physical.firstOrNull { text(it.device, "carrier") == "1" }
        return when {
            // A VPN counts as the network below it
            inUse != null -> kindOf(inUse.device)

            virtual.any { it.isDefault } -> NetworkKind.OTHER

            else -> null
        }
    }

    private fun kindOf(device: String): NetworkKind {
        val type = text(device, "uevent").lines().find { it.startsWith("DEVTYPE=") }?.substringAfter('=')
        return when {
            type == "wlan" || File(folder(device), "wireless").exists() -> NetworkKind.WIFI
            type == "wwan" || device.startsWith("wwan") -> NetworkKind.CELLULAR
            else -> NetworkKind.WIRED
        }
    }

    private class Route(
        val device: String,
        val isDefault: Boolean,
    )

    /** Device, destination, gateway, flags, use counts, metric and mask, with a line of names above. */
    private fun routes(): List<Route> =
        table("proc/net/route").drop(1).mapNotNull { row ->
            row.takeIf { it.size > MASK && it[FLAGS].isUsable() }?.let {
                Route(it[0], isDefault = it[DESTINATION].isZero() && it[MASK].isZero())
            }
        }

    /** Destination and its length first, flags and device last. */
    private fun routes6(): List<Route> =
        table("proc/net/ipv6_route").mapNotNull { row ->
            // Every device has a route to its neighbours, also one without a network
            row.takeIf { it.size > DEVICE_6 && it[FLAGS_6].isUsable() && it[0].isZero() && it[1].isZero() }?.let {
                Route(it[DEVICE_6], isDefault = true)
            }
        }

    private fun table(path: String): List<List<String>> =
        read(File(root, path)).lines().map { line -> line.split(' ', '\t').filter { it.isNotBlank() } }

    private fun folder(device: String) = File(root, "sys/class/net/$device")

    private fun text(
        device: String,
        name: String,
    ) = read(File(folder(device), name)).trim()

    private fun String.isZero() = all { it == '0' }

    private fun String.isUsable(): Boolean {
        val flags = toLongOrNull(HEX) ?: 0
        return flags and UP != 0L && flags and REJECT == 0L
    }

    private companion object {
        val INTERVAL = 10.seconds
        const val HEX = 16
        const val UP = 0x1L
        const val REJECT = 0x200L

        const val DESTINATION = 1
        const val FLAGS = 3
        const val MASK = 7
        const val FLAGS_6 = 8
        const val DEVICE_6 = 9

        /** A file of the system that cannot be read, like `carrier` of a device that is off, is empty. */
        fun read(file: File): String =
            try {
                file.readText()
            } catch (_: IOException) {
                ""
            }

        fun elsewhere(): NetworkKind? =
            try {
                NetworkInterface
                    .networkInterfaces()
                    .anyMatch { it.isUp && !it.isLoopback && !it.isPointToPoint && it.inetAddresses.hasMoreElements() }
                    .let { isUp -> NetworkKind.OTHER.takeIf { isUp } }
            } catch (_: SocketException) {
                null
            }
    }
}
