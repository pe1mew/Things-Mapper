// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop.provisioning

import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.DisplaySettings
import nl.pe1mew.thingsmapper.core.EndpointAuth
import nl.pe1mew.thingsmapper.core.EndpointInput
import nl.pe1mew.thingsmapper.core.EndpointProblem
import nl.pe1mew.thingsmapper.core.FixedValues
import nl.pe1mew.thingsmapper.core.HttpHeader
import nl.pe1mew.thingsmapper.core.InterfaceModule
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.NetworkSourceModule
import nl.pe1mew.thingsmapper.core.PayloadFormat
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionSourceModule
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.Theme
import nl.pe1mew.thingsmapper.core.UploadSettings
import org.tomlj.Toml
import org.tomlj.TomlParseResult
import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.absolute
import kotlin.io.path.exists

/** Finds and reads the provisioning file (FDS §3.7); the app never writes it. */
internal class ProvisioningReader(
    private val modules: List<InterfaceModule>,
    private val environment: (String) -> String? = System::getenv,
    private val user: String = System.getProperty("user.name"),
) {
    /** Reads [asked], the file of `--config`, or else the first of [places] that exists. Never more than one. */
    fun read(
        asked: Path?,
        places: List<Path>,
    ): Provisioning {
        val file = asked ?: places.firstOrNull { it.exists() }
        return when {
            file == null -> Provisioning(null, emptyList())
            file.exists() -> read(file)
            else -> unread(null, listOf(ProvisioningProblem(ProblemKind.NO_FILE, "--config", detail = "$file")))
        }
    }

    private fun unread(
        file: Path?,
        problems: List<ProvisioningProblem>,
    ) = Provisioning(file, problems, names = null)

    private fun read(file: Path): Provisioning =
        try {
            val toml = Toml.parse(file)
            val faults =
                toml.errors().map {
                    ProvisioningProblem(ProblemKind.SYNTAX, "", it.position().line(), it.message.orEmpty())
                }
            if (faults.isEmpty()) File(file, toml).read() else unread(file, faults)
        } catch (e: IOException) {
            unread(file, listOf(ProvisioningProblem(ProblemKind.UNREADABLE, "", detail = "$e")))
        }

    private inner class File(
        private val file: Path,
        toml: TomlParseResult,
    ) {
        private val problems = mutableListOf<ProvisioningProblem>()
        private val values = FixedValues()
        private val root = Section(toml, "", problems)
        private val files = SecretFiles(checkNotNull(file.absolute().parent), environment, user)
        private val names = mutableSetOf<String>()
        private var kiosk = KioskChoice()

        fun read(): Provisioning {
            root.table("app")?.app()
            root.table("display")?.end(later = setOf("keep_screen_on", "night_brightness"))
            root.table("gnss")?.receiver()
            root.table("upload")?.uploads()
            root.table("storage")?.run {
                whole("limit_mb", 1..Int.MAX_VALUE)?.let { values[AppSettings.storageLimit] = it }
                end(later = setOf("export_dir"))
            }
            root.table("status_page")?.end(later = setOf("enabled", "port"))
            val profiles = profiles()
            root.end()
            return Provisioning(file, problems, values, kiosk, profiles, names)
        }

        private fun Section.app() {
            kiosk = KioskChoice(flag("kiosk") ?: false, flag("auto_start_mapping") ?: false)
            choice(
                "theme",
                Theme.entries.associateBy { it.name.lowercase() },
            )?.let { values[DisplaySettings.theme] = it }
            text("locale")?.let { values[AppSettings.language] = it }
            flag("show_all_settings")?.let { values[AppSettings.showAll] = it }
            end()
        }

        private fun Section.receiver() {
            when (text("source")) {
                "nmea" -> {
                    val module =
                        modules.filterIsInstance<PositionSourceModule>().find {
                            it.label == PositionLabel.NMEA
                        }
                    if (module == null) report(ProblemKind.NOT_IN_BUILD, "source")
                    val port = required("nmea_device")
                    if (module != null && port != null) {
                        values[ReceiverSettings.source] = module.id.value
                        values[ReceiverSettings.port] = port
                    }
                }

                "manual" -> {
                    val lat = decimal("latitude", -MAX_LAT..MAX_LAT)
                    val lon = decimal("longitude", -MAX_LON..MAX_LON)
                    listOf("latitude", "longitude").filterNot(::has).forEach { report(ProblemKind.MISSING, it) }
                    if (lat != null && lon != null) {
                        values[ReceiverSettings.source] = ReceiverSettings.MANUAL
                        values[ReceiverSettings.latitude] = lat
                        values[ReceiverSettings.longitude] = lon
                        values[ReceiverSettings.altitude] = decimal("altitude")
                    }
                }

                null -> {
                    if (!has("source")) report(ProblemKind.MISSING, "source")
                }

                else -> {
                    report(ProblemKind.WRONG_VALUE, "source", "not nmea or manual")
                }
            }
            whole("nmea_baud", 1..Int.MAX_VALUE)?.let { values[ReceiverSettings.baud] = it }
            // What belongs to the other source may stay in the file
            listOf("nmea_device").forEach(::text)
            listOf("latitude", "longitude", "altitude").forEach(::decimal)
            end()
        }

        private fun Section.uploads() {
            flag("consent")?.let { values[UploadSettings.consent] = it }
            flag("wifi_only")?.let { values[UploadSettings.wifiOnly] = it }
            text("experiment")?.let {
                values[MappingSettings.isExperiment] = it.isNotBlank()
                values[MappingSettings.experimentName] = it.trim()
            }
            table("custom")?.endpoint()
            end()
        }

        /** With anything wrong in it the endpoint stays off; the uploads to ttnmapper.org go on (TDS-5.4). */
        private fun Section.endpoint() {
            val before = faults
            val isOn = flag("enabled") ?: false
            val url = text("url")
            val auth = choice("auth", EndpointAuth.entries.associateBy { it.name.lowercase() }) ?: EndpointAuth.NONE
            val credentials = files.secret(this, "secret")
            choice("format", formats)?.let { values[UploadSettings.customFormat] = it }
            flag("send_failing_check")?.let { values[UploadSettings.sendFailingCheck] = it }
            val isAcknowledged = flag("insecure_acknowledged") ?: false
            val headers = tables("headers").mapNotNull { it.header() }
            end()
            if (url != null && faults == before) {
                val input = EndpointInput(Secret(url), auth, credentials, headers, isAcknowledged)
                val found = input.problems()
                found.forEach { report(it.kind(), it.key(), it.name) }
                if (found.isEmpty()) input.fix(values)
            }
            if (isOn && !has("url")) {
                report(ProblemKind.MISSING, "url")
            }
            values[UploadSettings.customEnabled] = isOn && url != null && faults == before
        }

        private fun Section.header(): HttpHeader? {
            val name = required("name")
            val value = text("value")?.let(::Secret) ?: files.secret(this, "value")
            if (listOf("value", "value_file", "value_env").none(::has)) report(ProblemKind.MISSING, "value")
            end()
            return if (name == null || value == null) null else HttpHeader(name, value)
        }

        private fun profiles(): List<Profile> {
            val reader = ProfileReader(modules.filterIsInstance<NetworkSourceModule>(), files, values)
            var active: Profile? = null
            val sections = root.tables("profiles")
            val profiles =
                sections.mapNotNull { section ->
                    val isActive = section.flag("active") ?: false
                    val profile = reader.read(section)
                    val isNew = section.text("name")?.let(names::add) ?: true
                    if (!isNew) section.report(ProblemKind.TWICE, "name")
                    if (isActive && active != null) section.report(ProblemKind.TWICE, "active")
                    if (isActive && active == null) active = profile
                    profile.takeIf { isNew }
                }
            (active ?: profiles.firstOrNull())?.let { values[AppSettings.activeProfile] = it.id.value }
            return profiles
        }
    }

    private companion object {
        const val MAX_LAT = 90.0
        const val MAX_LON = 180.0
        val formats = mapOf("ttnmapper" to PayloadFormat.INGRESS_V4, "tts_uplink" to PayloadFormat.TTS_UPLINK)
    }
}

private fun EndpointProblem.kind() =
    if (this == EndpointProblem.NOT_ENCRYPTED) ProblemKind.NOT_ENCRYPTED else ProblemKind.WRONG_VALUE

private fun EndpointProblem.key() =
    when (this) {
        EndpointProblem.URL, EndpointProblem.NOT_ENCRYPTED -> "url"
        EndpointProblem.CREDENTIALS -> "secret_file"
        EndpointProblem.HEADER_NAME, EndpointProblem.HEADER_VALUE -> "headers"
    }
