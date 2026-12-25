// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import kotlinx.coroutines.CoroutineScope
import nl.pe1mew.thingsmapper.core.AppInfo
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.Connectivity
import nl.pe1mew.thingsmapper.core.HttpPort
import nl.pe1mew.thingsmapper.core.InterfaceModule
import nl.pe1mew.thingsmapper.core.LinkTransport
import nl.pe1mew.thingsmapper.core.TilePort
import nl.pe1mew.thingsmapper.interfaces.InstalledInterfaces
import nl.pe1mew.thingsmapper.net.DesktopConnectivity
import nl.pe1mew.thingsmapper.net.HttpTiles
import nl.pe1mew.thingsmapper.net.HttpUploads
import nl.pe1mew.thingsmapper.net.MqttTransport
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.Path

/** What the application uses of the computer it runs on; a test has another one. */
internal class Computer(
    val folders: Folders = Folders(),
    val modules: List<InterfaceModule> = InstalledInterfaces.all,
    val clock: Clock = SystemClock(),
    val network: Network = Network(),
    val keyring: () -> Keyring? = { SecretServiceKeyring.open() },
    private val root: Path = Path("/"),
) {
    class Network(
        val mqtt: (Clock) -> LinkTransport = ::MqttTransport,
        val http: (userAgent: String) -> HttpPort = ::HttpUploads,
        val connectivity: (CoroutineScope) -> Connectivity = ::DesktopConnectivity,
        val tiles: (userAgent: String) -> TilePort = ::HttpTiles,
    )

    private val isLinux = Files.exists(root.resolve("proc/version"))

    /** Null where the system has no such id: that is for development. */
    val machine: (() -> String)? = if (isLinux) ({ read("etc/machine-id") }) else null

    val app: AppInfo =
        AppInfo(
            BuildInfo.version,
            platform = if (isLinux) "linux" else System.getProperty("os.name").substringBefore(' ').lowercase(),
            system =
                name(read("etc/os-release"))
                    ?: "${System.getProperty("os.name")} ${System.getProperty("os.version")}",
            BuildInfo.builtAt,
        )

    private fun read(file: String): String =
        root
            .resolve(file)
            .takeIf(Files::isReadable)
            ?.let(Files::readString)
            .orEmpty()

    /** Such as `Debian GNU/Linux 12 (bookworm)`. */
    private fun name(release: String): String? =
        release
            .lines()
            .find { it.startsWith("PRETTY_NAME=") }
            ?.substringAfter('=')
            ?.trim('"', '\'')
}
