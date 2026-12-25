// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import org.junit.Assume.assumeTrue
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.util.concurrent.TimeUnit

/**
 * A GNOME Keyring of the test, on a D-Bus of its own; the keyring of the user is not touched. A test that uses it is
 * skipped where these programs are absent, unless `REQUIRE_KEYRING` is set.
 */
internal class PrivateKeyring : AutoCloseable {
    private val home = Files.createTempDirectory("keyring")
    private val running = mutableListOf<Process>()
    private val opened = mutableListOf<Keyring>()
    private var daemon: Process? = null

    var address = ""
        private set

    init {
        val isThere = listOf("dbus-daemon", "gnome-keyring-daemon").all { Files.exists(Path.of("/usr/bin", it)) }
        if (System.getenv("REQUIRE_KEYRING") == null) assumeTrue("GNOME Keyring is not installed", isThere)
        Files.setPosixFilePermissions(home, PosixFilePermissions.fromString("rwx------"))
        address = start("dbus-daemon", "--session", "--nofork", "--print-address").inputReader().readLine()
    }

    private fun start(vararg command: String): Process =
        ProcessBuilder(*command)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .apply {
                environment().keys.removeAll { it.startsWith("XDG_") || it == "DISPLAY" || it == "WAYLAND_DISPLAY" }
                environment() += listOf("HOME", "XDG_RUNTIME_DIR").associateWith { "$home" }
                environment()["DBUS_SESSION_BUS_ADDRESS"] = address
            }.start()
            .also(running::add)

    fun startUnlocked() {
        daemon =
            start("gnome-keyring-daemon", "--unlock", "--foreground", "--components=secrets").apply {
                outputStream.use { it.write("a password".toByteArray()) }
            }
    }

    /** Starts again as on a device that signs in without a password. */
    fun startLocked() {
        daemon?.destroy()
        daemon?.waitFor()
        daemon = start("gnome-keyring-daemon", "--foreground", "--components=secrets")
        Thread.sleep(2000)
    }

    /** A new connection, as after a restart of the app. */
    fun open(): Keyring {
        repeat(50) {
            SecretServiceKeyring.open(address)?.let { return it.also(opened::add) }
            Thread.sleep(100)
        }
        error("the keyring did not start")
    }

    override fun close() {
        opened.forEach { it.close() }
        running.reversed().forEach {
            it.destroy()
            it.waitFor(5, TimeUnit.SECONDS)
        }
        home.toFile().deleteRecursively()
    }
}
