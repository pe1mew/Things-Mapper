// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import nl.pe1mew.thingsmapper.ui.StartFailure

internal sealed interface Started {
    data object Busy : Started

    class Ready(
        val app: DesktopApp,
    ) : Started

    class Failed(
        val reason: StartFailure,
    ) : Started
}

/** Starts the app once, for the window, and closes it whichever way the process ends. */
internal class Start(
    private val options: Options,
    private val computer: Computer = Computer(),
) : AutoCloseable {
    @Volatile
    private var app: DesktopApp? = null

    @Suppress("TooGenericExceptionCaught") // Whatever it is, the user has to see why nothing happens
    suspend fun run(): Started =
        try {
            Started.Ready(DesktopApp.open(options, computer).also { app = it })
        } catch (_: AlreadyRunning) {
            Started.Failed(StartFailure.AlreadyRunning)
        } catch (e: Exception) {
            System.err.println("thingsmapper: $e")
            Started.Failed(StartFailure.Broken(e.message ?: "$e"))
        }

    override fun close() {
        app?.close()
    }
}
