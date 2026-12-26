// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.content.Context
import android.os.Build
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import nl.pe1mew.thingsmapper.core.AppInfo
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.EventType
import nl.pe1mew.thingsmapper.core.InstallationIdNotice
import nl.pe1mew.thingsmapper.core.LogLevel
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.MapperDevice
import nl.pe1mew.thingsmapper.core.MapperNetwork
import nl.pe1mew.thingsmapper.core.MapperStores
import nl.pe1mew.thingsmapper.core.Redactor
import nl.pe1mew.thingsmapper.core.SessionStores
import nl.pe1mew.thingsmapper.data.FileInstallationId
import nl.pe1mew.thingsmapper.data.FileSettings
import nl.pe1mew.thingsmapper.data.KeystoreSecrets
import nl.pe1mew.thingsmapper.data.LocalDatabase
import nl.pe1mew.thingsmapper.data.LogFiles
import nl.pe1mew.thingsmapper.data.LoggedEvents
import nl.pe1mew.thingsmapper.data.openDatabase
import nl.pe1mew.thingsmapper.interfaces.InstalledInterfaces
import nl.pe1mew.thingsmapper.map.TileStore
import nl.pe1mew.thingsmapper.net.AndroidConnectivity
import nl.pe1mew.thingsmapper.net.HttpTiles
import nl.pe1mew.thingsmapper.net.HttpUploads
import nl.pe1mew.thingsmapper.net.MqttTransport
import nl.pe1mew.thingsmapper.net.PemCertificates
import nl.pe1mew.thingsmapper.ui.PhoneRights
import nl.pe1mew.thingsmapper.ui.Shell
import nl.pe1mew.thingsmapper.ui.StartReport
import nl.pe1mew.thingsmapper.ui.SystemParts
import nl.pe1mew.thingsmapper.ui.TileSupply
import nl.pe1mew.thingsmapper.ui.UserFiles

/** Opens the files of the app on this phone and makes the [Mapper] out of them (TDS-10.1). */
internal class PhoneStart(
    private val context: Context,
    private val files: UserFiles,
    private val rights: PhoneRights,
) {
    private val redactor = Redactor()
    private val idNotices = mutableListOf<InstallationIdNotice>()
    private val info =
        AppInfo(
            BuildConfig.VERSION_NAME,
            platform = "android",
            system = "Android ${Build.VERSION.RELEASE}",
            EpochNanos(BuildConfig.BUILT_AT * NANOS),
        )

    /** Throws whatever keeps the files from being opened. */
    suspend fun run(): Shell {
        val settings = FileSettings("${context.filesDir}/settings.properties")
        val folder = context.filesDir.resolve("log")
        val log = LogFiles(folder.toPath(), redactor, LOG_SIZE) { settings.observe(AppSettings.logLevel).value }
        val phone = "${Build.MANUFACTURER} ${Build.MODEL}"
        log.log(LogLevel.INFO, "app") { "$VERSION on ${info.system}, $phone" }
        val scope = scope(log)
        // What must not reach another phone, not even beside a copy of the other files (TDS-5.4, TDS-5.5)
        val own = context.noBackupFilesDir
        val mapper =
            Mapper(
                info,
                InstalledInterfaces.all,
                stores(openDatabase(context, SystemClock), log),
                MapperNetwork(
                    MqttTransport(SystemClock),
                    HttpUploads(info.userAgent),
                    AndroidConnectivity(context),
                    PemCertificates(),
                ),
                MapperDevice(
                    settings,
                    KeystoreSecrets("$own/secrets.json"),
                    FileInstallationId("$own/installation.json", report = idNotices::add),
                    SystemClock,
                    redactor,
                ),
                scope,
            )
        val report = StartReport(mapper.open(), logs = "$folder")
        idNotices.filterIsInstance<InstallationIdNotice.Renewed>().forEach {
            mapper.diagnostics.record(EventType.ID_RENEWED, "${it.old?.value} to ${it.new.value}")
        }
        val tiles = TileSupply(HttpTiles(info.userAgent), TileStore("${context.cacheDir}/tiles", MOST_TILES))
        return Shell(mapper, report, tiles, system = SystemParts(files = files, rights = rights))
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

    private companion object {
        const val NANOS = 1_000_000_000L
        const val VERSION = "Things Mapper ${BuildConfig.VERSION_NAME} (${BuildConfig.GIT_SHA})"

        /** In bytes: 1 GB (FDS-8.2). Android takes from it when the phone gets full. */
        const val MOST_TILES = 1_000_000_000L

        /** In bytes, of each of the five files. */
        const val LOG_SIZE = 2_000_000
    }
}
