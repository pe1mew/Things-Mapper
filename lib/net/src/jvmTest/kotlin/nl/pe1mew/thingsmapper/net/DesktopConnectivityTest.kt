// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.NetworkKind
import nl.pe1mew.thingsmapper.core.NetworkState
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/** TDS-6.3, on copies of the files of Linux. */
@OptIn(ExperimentalCoroutinesApi::class)
class DesktopConnectivityTest {
    private val root = createTempDirectory("network").toFile()
    private val v4 = mutableListOf<String>()
    private val v6 = mutableListOf<String>()

    @AfterTest
    fun clean() {
        root.deleteRecursively()
    }

    private fun write(
        path: String,
        text: String,
    ) = File(root, path).run {
        parentFile.mkdirs()
        writeText(text)
    }

    private fun device(
        name: String,
        type: String? = null,
        carrier: String = "1",
        isPhysical: Boolean = true,
    ) {
        val lines = listOfNotNull(type?.let { "DEVTYPE=$it" }, "INTERFACE=$name", "IFINDEX=2")
        write("sys/class/net/$name/uevent", lines.joinToString("\n", postfix = "\n"))
        write("sys/class/net/$name/carrier", "$carrier\n")
        if (isPhysical) File(root, "sys/class/net/$name/device").mkdirs()
    }

    private fun route(
        device: String,
        destination: String = "00000000",
        mask: String = "00000000",
        flags: String = "0003",
    ) {
        v4 += "$device\t$destination\t0114A8C0\t$flags\t0\t0\t100\t$mask\t0\t0\t0"
    }

    private fun route6(
        device: String,
        length: String = "00",
        flags: String = "00000003",
    ) {
        val none = "0".repeat(32)
        v6 += "$none $length $none 00 fe800000000000000000000000000001 00000400 00000001 00000000 $flags     $device"
    }

    private fun save() {
        val names = "Iface\tDestination\tGateway \tFlags\tRefCnt\tUse\tMetric\tMask\t\tMTU\tWindow\tIRTT"
        write("proc/net/route", (listOf(names) + v4).joinToString("\n", postfix = "\n"))
        write("proc/net/ipv6_route", v6.joinToString("\n", postfix = "\n"))
    }

    private fun TestScope.monitor() = DesktopConnectivity(backgroundScope, root, StandardTestDispatcher(testScheduler))

    private fun kind(): NetworkKind? {
        save()
        var state: NetworkState? = null
        runTest { state = monitor().network.value }
        assertEquals(state?.kind != null, state?.online)
        v4.clear()
        v6.clear()
        return state?.kind
    }

    @Test
    fun theDeviceTellsTheKind() {
        device("eth0")
        device("wlan0", "wlan")
        device("wwan0", "wwan")
        route("eth0")
        assertEquals(NetworkKind.WIRED, kind())
        route("wlan0")
        assertEquals(NetworkKind.WIFI, kind())
        route("wwan0")
        assertEquals(NetworkKind.CELLULAR, kind())
        route6("wlan0")
        assertEquals(NetworkKind.WIFI, kind())
    }

    @Test
    fun withoutARouteThereIsNoNetwork() {
        device("eth0")
        assertEquals(null, kind())
        route6("lo", flags = "00200200")
        route6("eth0", flags = "00000002")
        route("eth0", flags = "0002")
        route6("eth0", length = "40")
        assertEquals(null, kind())
        route("eth0", flags = "0200")
        assertEquals(null, kind())
    }

    /** NetworkManager leaves the route of a cable for a while after it was pulled out. */
    @Test
    fun aCableThatIsPulledOutIsNoNetwork() {
        device("eth0", carrier = "0")
        device("wlan0", "wlan")
        route("eth0")
        assertEquals(null, kind())
        route("eth0")
        route("wlan0")
        assertEquals(NetworkKind.WIFI, kind())
    }

    /** The default route decides, not the first device in the table. */
    @Test
    fun theDefaultRouteComesFirst() {
        device("eth0")
        device("wwan0", "wwan")
        route("eth0", "0014A8C0", "00FFFFFF")
        route("wwan0")
        assertEquals(NetworkKind.CELLULAR, kind())
    }

    /** The user's own server may stand on a network that goes nowhere else. */
    @Test
    fun aLocalNetworkIsANetwork() {
        device("wlan0", "wlan")
        device("docker0", isPhysical = false)
        route("docker0", "000011AC", "0000FFFF")
        assertEquals(null, kind())
        route("wlan0", "0014A8C0", "00FFFFFF")
        assertEquals(NetworkKind.WIFI, kind())
    }

    @Test
    fun aVpnCountsAsWhatIsBelowIt() {
        device("wg0", isPhysical = false)
        device("wwan0", "wwan")
        route("wg0")
        route("wwan0", "0014A8C0", "00FFFFFF")
        assertEquals(NetworkKind.CELLULAR, kind())
        route("wg0")
        assertEquals(NetworkKind.OTHER, kind())
    }

    /** TC-UP-29: noticed within 10 s. */
    @Test
    fun aChangeIsNoticed() =
        runTest {
            device("eth0")
            save()
            val monitor = monitor()
            runCurrent()
            assertEquals(false, monitor.network.value.online)
            route("eth0")
            save()
            advanceTimeBy(10.seconds)
            runCurrent()
            assertEquals(NetworkState(true, NetworkKind.WIRED), monitor.network.value)
            device("eth0", carrier = "0")
            advanceTimeBy(10.seconds)
            runCurrent()
            assertEquals(NetworkState(false, null), monitor.network.value)
        }

    /** On the computer of a developer; it must not throw. */
    @Test
    fun anotherSystemOnlyKnowsWhetherThereIsOne() =
        runTest {
            val state = monitor().network.value
            assertEquals(if (state.online) NetworkKind.OTHER else null, state.kind)
        }
}
