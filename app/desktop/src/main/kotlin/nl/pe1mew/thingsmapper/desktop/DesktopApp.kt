// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.Diagnostics
import nl.pe1mew.thingsmapper.core.EventType
import nl.pe1mew.thingsmapper.core.InstallationIdNotice
import nl.pe1mew.thingsmapper.core.LogLevel
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.MapperDevice
import nl.pe1mew.thingsmapper.core.MapperNetwork
import nl.pe1mew.thingsmapper.core.MapperStores
import nl.pe1mew.thingsmapper.core.Redactor
import nl.pe1mew.thingsmapper.core.SessionStores
import nl.pe1mew.thingsmapper.core.SettingsStore
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.data.FileInstallationId
import nl.pe1mew.thingsmapper.data.FileSecrets
import nl.pe1mew.thingsmapper.data.FileSettings
import nl.pe1mew.thingsmapper.data.LocalDatabase
import nl.pe1mew.thingsmapper.data.LogFiles
import nl.pe1mew.thingsmapper.data.LoggedEvents
import nl.pe1mew.thingsmapper.data.openDatabase
import nl.pe1mew.thingsmapper.desktop.provisioning.Provisioning
import nl.pe1mew.thingsmapper.desktop.provisioning.ProvisioningReader
import nl.pe1mew.thingsmapper.map.TileStore
import nl.pe1mew.thingsmapper.map.TouchScreen
import nl.pe1mew.thingsmapper.net.PemCertificates
import nl.pe1mew.thingsmapper.ui.Shell
import nl.pe1mew.thingsmapper.ui.StartNotice
import nl.pe1mew.thingsmapper.ui.StartReport
import nl.pe1mew.thingsmapper.ui.SystemParts
import nl.pe1mew.thingsmapper.ui.TileSupply
import java.nio.file.Files
import kotlin.time.Duration.Companion.seconds

/** Another copy of the app runs already. */
internal class AlreadyRunning : Exception("Things Mapper is running already")

/** The application on this computer with all its files open; [close] it in the end. */
internal class DesktopApp private constructor(
    val shell: Shell,
    private val open: OpenParts,
) : AutoCloseable {
    val mapper: Mapper get() = shell.mapper

    /**
     * When the process ends without a *Stop*: the session ends in order, and what waits for upload goes on waiting
     * (FDS-2.5). Safe to call again, and then it returns when the first call is ready.
     */
    override fun close() =
        synchronized(open) {
            if (!open.isEmpty()) runBlocking { withTimeoutOrNull(LONGEST_END) { mapper.sessions.interrupt() } }
            open.close()
        }

    companion object {
        private val LONGEST_END = 10.seconds

        /** In bytes: 1 GB (FDS-8.2). */
        private const val MOST_TILES = 1_000_000_000L

        /** Throws an [AlreadyRunning], or whatever keeps the files from being opened. */
        @Suppress("TooGenericExceptionCaught") // Whatever it is, the files have to be closed
        suspend fun open(
            options: Options,
            computer: Computer = Computer(),
        ): DesktopApp {
            val open = OpenParts()
            return try {
                DesktopStart(options, computer, open).run()
            } catch (e: Throwable) {
                open.close()
                throw e
            }
        }
    }

    private class DesktopStart(
        private val options: Options,
        private val computer: Computer,
        private val open: OpenParts,
    ) {
        private val folders = computer.folders
        private val redactor = Redactor()
        private val idNotices = mutableListOf<InstallationIdNotice>()

        suspend fun run(): DesktopApp {
            open += InstanceLock.take(folders.lock) ?: throw AlreadyRunning()
            val stored = FileSettings("${folders.settings}")
            val file = ProvisioningReader(computer.modules).read(options.config, folders.provisioning)
            val settings = file.values.over(stored)
            val log = LogFiles(folders.log, redactor) { settings.observe(AppSettings.logLevel).value }
            open += log
            log.log(LogLevel.INFO, "app") { "$BuildInfo on ${computer.app.system}" }
            val scope = scope(log)
            val keyring = computer.keyring()
            keyring?.let { open += it }
            val secrets = DesktopSecrets(keyring, FileSecrets("${folders.secrets}"), log)
            val id = FileInstallationId("${folders.installation}", computer.machine, idNotices::add)
            val database = openDatabase(folders.database, computer.clock)
            open += AutoCloseable { runBlocking { database.close() } }
            open += AutoCloseable { scope.cancel() }
            file.store(database.profiles)

            val mapper =
                Mapper(
                    computer.app,
                    computer.modules,
                    stores(database, log),
                    with(computer.network) {
                        MapperNetwork(
                            mqtt(computer.clock),
                            http(computer.app.userAgent),
                            connectivity(scope),
                            PemCertificates(),
                        )
                    },
                    MapperDevice(settings, file.values.over(secrets), id, computer.clock, redactor),
                    scope,
                )
            val report =
                StartReport(mapper.open(), notices(file, settings, secrets.hasKeyring), logs = "${folders.log}")
            file.tell(mapper)
            idNotices.forEach { it.record(mapper.diagnostics) }

            val isKiosk = options.isKiosk || file.kiosk.isOn
            if (isKiosk && file.kiosk.startsMapping) {
                mapper.start()?.let { mapper.diagnostics.record(EventType.NOT_STARTED, "$it") }
            }
            val tiles =
                TileSupply(computer.network.tiles(computer.app.userAgent), TileStore("${folders.tiles}", MOST_TILES))
            // Compose gives a window one finger only, and the kiosk knows its display (TDS-7.3)
            val fingers = if (isKiosk) TouchScreen().fingers() else emptyFlow()
            // The kiosk has a USB stick in place of dialogs (WP-3.1)
            val files = if (isKiosk) null else DesktopFiles()
            return DesktopApp(Shell(mapper, report, tiles, isKiosk, SystemParts(fingers, files)), open)
        }

        private fun scope(log: LogFiles): CoroutineScope {
            val faults = CoroutineExceptionHandler { _, e -> log.log(LogLevel.ERROR, "app", e) { "a part has failed" } }
            return CoroutineScope(SupervisorJob() + Dispatchers.Default + faults)
        }

        private fun stores(
            database: LocalDatabase,
            log: LogFiles,
        ) = with(database) {
            MapperStores(
                SessionStores(sessions, measurements, fixes, outbox, profiles),
                targets,
                LoggedEvents(events, log),
            )
        }

        private fun notices(
            file: Provisioning,
            settings: SettingsStore,
            hasKeyring: Boolean,
        ): List<StartNotice> {
            val mistakes = file.problems.filter { it.kind.isError }.map { "$it" }
            val isPlain = !hasKeyring && Files.exists(folders.secrets)
            val sendsFailing = settings.observe(UploadSettings.sendFailingCheck).value
            return listOfNotNull(
                StartNotice.FileProblems(mistakes).takeIf { mistakes.isNotEmpty() },
                StartNotice.PlainSecrets.takeIf { isPlain && !settings.observe(AppSettings.knowsPlainSecrets).value },
                StartNotice.SendsFailing.takeIf {
                    sendsFailing && UploadSettings.sendFailingCheck in file.values &&
                        settings.observe(UploadSettings.customEnabled).value
                },
            )
        }

        /** Which file was used, and everything that is wrong in it (FDS-15.2). */
        private suspend fun Provisioning.tell(mapper: Mapper) {
            val places = listOfNotNull(options.config).ifEmpty { folders.provisioning }.joinToString()
            mapper.diagnostics.record(EventType.SETTINGS_FILE, "${file ?: "none"}, out of $places")
            problems.forEach { mapper.diagnostics.record(EventType.SETTINGS_FILE, "$it") }
        }

        private suspend fun InstallationIdNotice.record(to: Diagnostics) =
            when (this) {
                is InstallationIdNotice.Renewed -> to.record(EventType.ID_RENEWED, "${old?.value} to ${new.value}")
                InstallationIdNotice.MachineUnknown -> to.record(EventType.ID_NOT_GUARDED)
            }
    }
}

/** What has to be closed, the last one first. */
private class OpenParts : AutoCloseable {
    private val parts = ArrayDeque<AutoCloseable>()

    fun isEmpty() = parts.isEmpty()

    operator fun plusAssign(part: AutoCloseable) = parts.addFirst(part)

    override fun close() {
        while (parts.isNotEmpty()) parts.removeFirst().close()
    }
}
