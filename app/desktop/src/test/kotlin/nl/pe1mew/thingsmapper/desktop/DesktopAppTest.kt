// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.HttpAnswer
import nl.pe1mew.thingsmapper.core.HttpHeader
import nl.pe1mew.thingsmapper.core.HttpPort
import nl.pe1mew.thingsmapper.core.HttpRequest
import nl.pe1mew.thingsmapper.core.RawMessage
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SessionEnd
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.core.TileAnswer
import nl.pe1mew.thingsmapper.core.TilePort
import nl.pe1mew.thingsmapper.core.TileValidators
import nl.pe1mew.thingsmapper.data.openDatabase
import nl.pe1mew.thingsmapper.testing.ScriptedConnectivity
import nl.pe1mew.thingsmapper.testing.ScriptedTransport
import nl.pe1mew.thingsmapper.ui.StartFailure
import nl.pe1mew.thingsmapper.ui.StartNotice
import org.junit.Assume.assumeTrue
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.io.path.createDirectories
import kotlin.io.path.div
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.walk
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** The whole application of the desktop on files of its own; only the servers are stand-ins. */
class DesktopAppTest {
    private val root = Files.createTempDirectory("desktop-app")
    private val home = root / "home"
    private val folders = Folders({ null }, home)
    private val broker = ScriptedTransport()
    private val requests = CopyOnWriteArrayList<HttpRequest>()
    private val key = "NNSXS." + "A".repeat(39) + "." + "B".repeat(52)
    private val open = mutableListOf<DesktopApp>()

    @BeforeTest
    fun prepare() {
        assumeTrue("Windows", "posix" in root.fileSystem.supportedFileAttributeViews())
        (root / "etc").createDirectories()
        (root / "proc").createDirectories()
        (root / "proc/version").writeText("Linux")
        (root / "etc/machine-id").writeText("one\n")
        (root / "etc/os-release").writeText("NAME=Debian\nPRETTY_NAME=\"Debian GNU/Linux 12 (bookworm)\"\n")
    }

    @AfterTest
    fun clean() {
        open.forEach { it.close() }
        root.toFile().deleteRecursively()
    }

    private val http =
        object : HttpPort {
            override suspend fun send(request: HttpRequest): HttpAnswer {
                requests += request
                return HttpAnswer.Response(200, "application/json", """{"success":true}""")
            }

            override suspend fun get(
                url: Secret,
                headers: List<HttpHeader>,
            ): HttpAnswer = HttpAnswer.NoAnswer("not in this test")

            override suspend fun release() = Unit
        }

    private val noTiles =
        object : TilePort {
            override suspend fun get(
                url: String,
                validators: TileValidators,
            ) = TileAnswer.NoAnswer("no server in a test")
        }

    private fun computer(keyring: Keyring? = null) =
        Computer(
            folders,
            network = Computer.Network({ broker }, { http }, { ScriptedConnectivity() }, { noTiles }),
            keyring = { keyring },
            root = root,
        )

    private suspend fun open(
        vararg args: String,
        keyring: Keyring? = null,
    ): DesktopApp = DesktopApp.open(Options.parse(args.toList()), computer(keyring)).also { open += it }

    private fun provision(
        app: String = "",
        upload: String = "consent = true",
        gnss: String = "source = \"manual\"\nlatitude = 52.1\nlongitude = 5.2",
    ) {
        folders.config.createDirectories()
        val secret = folders.config / "key"
        secret.writeText(key)
        Files.setPosixFilePermissions(secret, PosixFilePermissions.fromString("rw-------"))
        (folders.config / "config.toml").writeText(
            """
            |[app]
            |$app
            |[gnss]
            |$gnss
            |[upload]
            |$upload
            |[[profiles]]
            |name = "Van"
            |type = "tts_v3"
            |host = "eu1.cloud.thethings.network"
            |application_id = "my-app"
            |tenant_id = "ttn"
            |api_key_file = "key"
            |device_ids = ["node-1"]
            """.trimMargin(),
        )
    }

    private fun test(block: suspend CoroutineScope.() -> Unit) = runBlocking(block = block)

    private fun uplink(): RawMessage {
        val now = Instant.now()
        val json =
            """
            {"end_device_ids":{"device_id":"node-1","dev_eui":"0011223344556677",
             "application_ids":{"application_id":"my-app"}},"received_at":"$now",
             "uplink_message":{"f_port":1,"f_cnt":7,"frm_payload":"AQ==","rx_metadata":[{"gateway_ids":
             {"gateway_id":"gw-1","eui":"AA11223344556677"},"rssi":-97,"channel_rssi":-97,"snr":7.5}],
             "settings":{"data_rate":{"lora":{"bandwidth":125000,"spreading_factor":7}},"frequency":"868100000"},
             "received_at":"$now","network_ids":{"net_id":"000013","tenant_id":"ttn","cluster_id":"eu1"}}}
            """.trimIndent()
        return RawMessage("v3/my-app@ttn/devices/node-1/up", json.encodeToByteArray(), SystemClock().now())
    }

    private suspend fun DesktopApp.awaitRunning() =
        withTimeout(10.seconds) { mapper.sessions.state.first { it is SessionState.Running } }

    private suspend fun DesktopApp.session() =
        mapper.stores.session.sessions
            .sessions()
            .first()
            .first()

    private suspend fun DesktopApp.events() =
        mapper.stores.events
            .events()
            .first()
            .map { it.message }

    @Test
    fun mapsWithNothingButTheProvisioningFile() =
        test {
            provision()
            val app = open()
            assertFalse(app.shell.isKiosk)
            assertTrue(
                app.shell.report.notices
                    .isEmpty(),
                "${app.shell.report}",
            )
            assertNull(app.mapper.start())
            app.awaitRunning()
            broker.last.receive(uplink())
            withTimeout(20.seconds) { while (requests.isEmpty()) delay(50) }

            val measurement =
                app.mapper.stores.session.measurements
                    .measurements(app.session().id)
                    .toList()
                    .single()
            assertEquals(52.1 to 5.2, measurement.position?.run { lat to lon })
            assertEquals("https://integrations.ttnmapper.org/android/v4/", requests.single().url.reveal())
            assertTrue(folders.installation.readText().contains(app.session().installationId.value))
            assertEquals(
                "ThingsMapper/${BuildInfo.version} (linux; Debian GNU/Linux 12 bookworm)",
                app.session().userAgent,
            )

            app.mapper.sessions.stop()
            assertEquals(SessionEnd.STOP, app.session().endedBy)
            app.close()
            val withKey = home.walk().filter { key in String(Files.readAllBytes(it), Charsets.ISO_8859_1) }.toList()
            assertEquals(listOf(folders.config / "key"), withKey)
        }

    @Test
    fun theEndOfTheProcessInterruptsTheSessionInOrder() =
        test {
            provision(upload = "consent = false")
            val app = open()
            app.mapper.start()
            app.awaitRunning()
            app.close()
            app.close()
            assertTrue(broker.last.isClosed)
            val database = openDatabase(folders.database, SystemClock())
            val session =
                database.sessions
                    .sessions()
                    .first()
                    .single()
            database.close()
            assertEquals(SessionEnd.INTERRUPTED, session.endedBy)
            val next = open()
            val told = next.shell.report.recovery.sessions
            assertEquals(session.id, told.single().session)
            assertIs<SessionState.Idle>(next.mapper.sessions.state.value)
        }

    @Test
    fun onlyOneCopyRuns() =
        test {
            val first = open()
            val second = Start(Options(), computer())
            assertEquals(StartFailure.AlreadyRunning, assertIs<Started.Failed>(second.run()).reason)
            second.close()
            assertEquals(StartProblem.NO_PROFILE, first.mapper.start())
            first.close()
            assertIs<Started.Ready>(second.run())
            second.close()
        }

    @Test
    fun aDatabaseThatCannotBeOpenedIsToldAndHoldsNothing() =
        test {
            folders.data.createDirectories()
            folders.database.writeText("this is no database, but it is longer than its header is".repeat(20))
            val start = Start(Options(), computer())
            assertIs<StartFailure.Broken>(assertIs<Started.Failed>(start.run()).reason)
            Files.delete(folders.database)
            assertIs<Started.Ready>(start.run())
            start.close()
        }

    @Test
    fun onlyTheKioskStartsByItself() =
        test {
            provision(app = "auto_start_mapping = true", upload = "")
            val desktop = open()
            assertIs<SessionState.Idle>(desktop.mapper.sessions.state.value)
            desktop.close()
            val kiosk = open("--kiosk")
            assertTrue(kiosk.shell.isKiosk)
            kiosk.awaitRunning()
            kiosk.close()
            provision(app = "kiosk = true", upload = "")
            val waiting = open()
            assertTrue(waiting.shell.isKiosk)
            assertIs<SessionState.Idle>(waiting.mapper.sessions.state.value)
        }

    @Test
    fun aMistakeInTheFileIsShownAndTheRestWorks() =
        test {
            provision(gnss = "source = \"nmea\"", app = "colour = \"red\"")
            val app = open()
            val problems =
                assertIs<StartNotice.FileProblems>(
                    app.shell.report.notices
                        .single(),
                ).problems
            assertTrue(problems.any { "nmea_device" in it && "MISSING" in it }, "$problems")
            assertTrue(problems.any { it.startsWith("line 2") && "colour" in it }, "$problems")
            assertEquals(StartProblem.NO_POSITION_SOURCE, app.mapper.start())
            val events = app.events()
            assertTrue(events.any { "${folders.config}/config.toml, out of" in it && "/etc/thingsmapper" in it })
            assertTrue(events.any { "nmea_device" in it })
            assertTrue((folders.log / "thingsmapper.0.log").readText().contains("nmea_device"))
        }

    @Test
    fun warnsOnceThatKeysAreInAFile() =
        test {
            assertTrue(
                open()
                    .also { it.close() }
                    .shell.report.notices
                    .isEmpty(),
            )
            folders.config.createDirectories()
            folders.secrets.writeText("{}")
            Files.setPosixFilePermissions(folders.secrets, PosixFilePermissions.fromString("rw-------"))
            assertTrue(
                open(keyring = MemoryKeyring())
                    .also { it.close() }
                    .shell.report.notices
                    .isEmpty(),
            )
            val app = open()
            assertEquals(listOf(StartNotice.PlainSecrets), app.shell.report.notices)
            app.mapper.settings.set(AppSettings.knowsPlainSecrets, true)
            app.close()
            assertTrue(
                open()
                    .shell.report.notices
                    .isEmpty(),
            )
        }

    @Test
    fun saysAtEveryStartThatTheCheckIsOverridden() =
        test {
            val custom = "[upload.custom]\nurl = \"https://example.org/up\"\nsend_failing_check = true\nenabled = "
            provision(upload = custom + "true")
            repeat(
                2,
            ) {
                assertEquals(
                    listOf(StartNotice.SendsFailing),
                    open()
                        .also { it.close() }
                        .shell.report.notices,
                )
            }
            provision(upload = custom + "false")
            assertTrue(
                open()
                    .shell.report.notices
                    .isEmpty(),
            )
        }

    /** REQ-C-012: a copied home folder gets an id of its own. */
    @Test
    fun aCopyOnAnotherComputerGetsAnotherId() =
        test {
            open().close()
            val before = folders.installation.readText()
            assertTrue(folders.database.exists())
            (root / "etc/machine-id").writeText("two\n")
            val app = open()
            assertNotEquals(before, folders.installation.readText())
            assertTrue(app.events().any { it.startsWith("INSTALLATION_ID_RENEWED") })
        }
}
