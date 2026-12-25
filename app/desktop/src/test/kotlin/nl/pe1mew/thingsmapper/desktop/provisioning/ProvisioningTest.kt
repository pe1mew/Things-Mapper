// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop.provisioning

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.CustomEndpoint
import nl.pe1mew.thingsmapper.core.DisplaySettings
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.PayloadFormat
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.Theme
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.interfaces.InstalledInterfaces
import nl.pe1mew.thingsmapper.testing.MemorySecrets
import nl.pe1mew.thingsmapper.testing.MemorySettings
import nl.pe1mew.thingsmapper.testing.MemoryStorage
import nl.pe1mew.thingsmapper.testing.TestClock
import org.junit.Assume.assumeTrue
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.createParentDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** TC-KI-09, and of TC-KI-03 what needs no screen. */
class ProvisioningTest {
    private val folder = Files.createTempDirectory("provisioning")
    private val file = folder.resolve("config.toml")
    private val environment = mutableMapOf<String, String>()
    private val key = "NNSXS." + "A".repeat(39) + "." + "B".repeat(52)

    @BeforeTest
    fun onlyWhereFilesHaveRights() = assumeTrue("Windows", "posix" in folder.fileSystem.supportedFileAttributeViews())

    @AfterTest
    fun clean() {
        folder.toFile().deleteRecursively()
    }

    private fun write(
        name: String,
        text: String,
        rights: String = "rw-------",
    ): Path =
        folder.resolve(name).createParentDirectories().apply {
            writeText(text)
            Files.setPosixFilePermissions(this, PosixFilePermissions.fromString(rights))
        }

    private fun reader(user: String = System.getProperty("user.name")) =
        ProvisioningReader(InstalledInterfaces.all, environment::get, user)

    private fun read(text: String): Provisioning {
        write(file.fileName.toString(), text.trimIndent())
        return reader().read(null, listOf(file))
    }

    private fun Provisioning.kinds() = problems.map { it.kind }

    private fun Provisioning.assertProblem(
        kind: ProblemKind,
        key: String,
        line: Int?,
    ) = assertEquals(listOf(Triple(kind, key, line)), problems.map { Triple(it.kind, it.key, it.line) }, "$problems")

    private fun <T> Provisioning.value(key: SettingKey<T>): T = values.over(MemorySettings()).observe(key).value

    private suspend fun Provisioning.endpoint() =
        CustomEndpoint(values.over(MemorySettings()), values.over(MemorySecrets())).read()

    private val tts =
        """
        [[profiles]]
        name = "TTN"
        type = "tts_v3"
        host = "eu1.cloud.thethings.network"
        application_id = "my-app"
        api_key_env = "KEY"
        """.trimIndent()

    /** The example in the functional design is a right file. */
    @Test
    fun theExampleOfTheDesign() =
        runTest {
            val design = Path.of("../../design/03-fds.md").readText()
            val example = design.substringAfter("```toml\n").substringBefore("```")
            write("secrets/custom-endpoint.key", "a-token\n")
            write("secrets/ttn-eu1.key", key + "\n", rights = "r--------")
            val found = read(example)
            assertEquals(
                setOf("display.keep_screen_on", "storage.export_dir", "status_page.enabled", "status_page.port"),
                found.problems.map { it.key }.toSet(),
            )
            assertEquals(setOf(ProblemKind.NOT_YET), found.kinds().toSet())
            assertEquals(KioskChoice(isOn = true, startsMapping = true), found.kiosk)
            assertEquals(Theme.AUTO to "nl", found.run { value(DisplaySettings.theme) to value(AppSettings.language) })
            assertEquals("position-serial", found.value(ReceiverSettings.source))
            assertEquals(
                "/dev/serial0" to 9600,
                found.run {
                    value(ReceiverSettings.port) to
                        value(ReceiverSettings.baud)
                },
            )
            assertTrue(found.value(UploadSettings.consent))
            assertTrue(found.value(UploadSettings.customEnabled))
            assertFalse(found.value(MappingSettings.isExperiment))
            assertEquals(1024, found.value(AppSettings.storageLimit))
            val target = assertNotNull(found.endpoint())
            assertEquals(listOf("Bearer a-token", "{experiment}"), target.headers.map { it.value.reveal() })
            val profile =
                Profile(
                    id = ProfileId("file:TTN eu1"),
                    name = "TTN eu1",
                    type = NetworkServerType.TTS_V3,
                    host = "eu1.cloud.thethings.network",
                    port = 8883,
                    applicationId = "my-app",
                    tenantId = "ttn",
                    deviceIds = listOf("mapper-01"),
                    positionModes = mapOf("mapper-01" to NodeMode(PositionMode.APP, setByUser = true)),
                )
            val read = found.profiles.single()
            assertEquals(profile, read.copy(secretRef = null))
            assertEquals(Secret(key), found.values.over(MemorySecrets()).get(assertNotNull(read.secretRef)))
            assertEquals("file:TTN eu1", found.value(AppSettings.activeProfile))
        }

    @Test
    fun exactlyOneFileIsRead() {
        val user = write("user.toml", "[app]\nlocale = \"nl\"")
        val system = write("system.toml", "[app]\nlocale = \"en\"\nkiosk = true")
        val asked = write("asked.toml", "[app]\nkiosk = true")
        val none = folder.resolve("none.toml")
        reader().read(null, listOf(user, system)).run {
            assertEquals(user, file)
            assertEquals("nl" to false, value(AppSettings.language) to kiosk.isOn)
        }
        assertEquals(system, reader().read(null, listOf(none, system)).file)
        reader().read(asked, listOf(user, system)).run {
            assertEquals(asked, file)
            assertEquals("" to true, value(AppSettings.language) to kiosk.isOn)
        }
        reader().read(none, listOf(user, system)).run {
            assertNull(file)
            assertEquals(listOf(ProblemKind.NO_FILE), kinds())
            assertEquals("" to false, value(AppSettings.language) to kiosk.isOn)
        }
        assertEquals(emptyList(), reader().read(null, listOf(none)).problems)
    }

    @Test
    fun aFileThatIsNotToml() {
        val found = read("[app]\nkiosk = true\nlocale = nl\n")
        assertEquals(listOf(ProblemKind.SYNTAX to 3), found.problems.map { it.kind to it.line })
        assertFalse(found.kiosk.isOn)
        assertEquals(listOf(ProblemKind.UNREADABLE), reader().read(folder, emptyList()).kinds())
    }

    @Test
    fun whatNobodyKnows() {
        read("[app]\nkisok = true").assertProblem(ProblemKind.UNKNOWN_KEY, "app.kisok", 2)
        read("# text\n[aap]\nkiosk = true").assertProblem(ProblemKind.UNKNOWN_KEY, "aap", 2)
        read("installation_id = \"x\"").assertProblem(ProblemKind.INSTALLATION_ID, "installation_id", 1)
        read("[app]\nkiosk = \"yes\"").assertProblem(ProblemKind.WRONG_TYPE, "app.kiosk", 2)
        read("[app]\ntheme = \"Dark\"").assertProblem(ProblemKind.WRONG_VALUE, "app.theme", 2)
        read("app = 1").assertProblem(ProblemKind.WRONG_TYPE, "app", 1)
    }

    @Test
    fun theReceiverAndTheFixedPosition() {
        val fixed =
            read("[gnss]\nsource = \"manual\"\nlatitude = 52\nlongitude = 5.1187\naltitude = 4.2\nnmea_baud = 9600")
        assertEquals(emptyList(), fixed.problems)
        assertEquals(ReceiverSettings.MANUAL, fixed.value(ReceiverSettings.source))
        val position = listOf(ReceiverSettings.latitude, ReceiverSettings.longitude, ReceiverSettings.altitude)
        assertEquals(listOf(52.0, 5.1187, 4.2), position.map { fixed.value(it) })
        read("[gnss]\nsource = \"manual\"\nlatitude = 91\nlongitude = 5").run {
            assertProblem(ProblemKind.WRONG_VALUE, "gnss.latitude", 3)
            assertEquals("", value(ReceiverSettings.source))
        }
        read("[gnss]\nsource = \"manual\"\nlatitude = 9").assertProblem(ProblemKind.MISSING, "gnss.longitude", 2)
        read("[gnss]\nsource = \"nmea\"").assertProblem(ProblemKind.MISSING, "gnss.nmea_device", 2)
        read("[gnss]\nsource = \"gpsd\"").assertProblem(ProblemKind.WRONG_VALUE, "gnss.source", 2)
        val withoutModule = ProvisioningReader(emptyList(), environment::get)
        write("config.toml", "[gnss]\nsource = \"nmea\"\nnmea_device = \"/dev/serial0\"")
        withoutModule.read(file, emptyList()).assertProblem(ProblemKind.NOT_IN_BUILD, "gnss.source", 2)
    }

    @Test
    fun onlyAFileThatNobodyElseCanRead() =
        runTest {
            val text = tts.replace("api_key_env = \"KEY\"", "api_key_file = \"a.key\"")
            for (rights in listOf("rw-r--r--", "rw--w----", "rw----r--", "rwx--x---")) {
                write("a.key", key, rights)
                val found = read(text)
                found.assertProblem(ProblemKind.SECRET_REFUSED, "profiles.api_key_file", 6)
                val detail = found.problems.single().detail
                val owner = System.getProperty("user.name")
                assertTrue(listOf("${folder.resolve("a.key")}", owner, rights).all { it in detail }, detail)
                assertEquals(emptyList(), found.profiles)
                assertNull(found.values.over(MemorySecrets()).get(SecretRef("file:TTN")), "read all the same")
            }
            write("a.key", key)
            assertEquals(1, read(text).profiles.size)
            // The same file, for a program that runs as somebody else
            assertEquals(listOf(ProblemKind.SECRET_REFUSED), reader("somebody").read(file, emptyList()).kinds())
            Files.delete(folder.resolve("a.key"))
            read(text).assertProblem(ProblemKind.SECRET_MISSING, "profiles.api_key_file", 6)
            Files.createDirectory(
                folder.resolve("a.key"),
                PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")),
            )
            read(text).assertProblem(ProblemKind.SECRET_REFUSED, "profiles.api_key_file", 6)
        }

    @Test
    fun aSecretFromTheEnvironment() {
        read(tts).assertProblem(ProblemKind.SECRET_MISSING, "profiles.api_key_env", 6)
        environment["KEY"] = key
        assertEquals(emptyList(), read(tts).problems)
        write("a.key", key)
        read("$tts\napi_key_file = \"a.key\"").assertProblem(ProblemKind.TWICE, "profiles.api_key_env", 6)
        read(tts.replace("api_key_env = \"KEY\"", "")).assertProblem(ProblemKind.MISSING, "profiles.api_key_file", 2)
    }

    @Test
    fun aFaultyProfileIsLeftOutAndTheOthersStay() {
        environment["KEY"] = key
        val second = tts.replace("TTN", "Second")

        fun leftOut(
            text: String,
            kind: ProblemKind,
            key: String,
        ) {
            val found = read("$text\n$second")
            assertEquals(listOf(kind to key), found.problems.map { it.kind to it.key }, "$text ${found.problems}")
            assertEquals(listOf("Second"), found.profiles.map { it.name })
            assertEquals("file:Second", found.value(AppSettings.activeProfile))
        }
        leftOut(tts.replace("eu1.cloud", "x/eu1.cloud"), ProblemKind.WRONG_VALUE, "profiles.host")
        leftOut(tts.replace("host =", "#"), ProblemKind.MISSING, "profiles.host")
        leftOut(tts.replace("my-app", "My App"), ProblemKind.WRONG_VALUE, "profiles.application_id")
        leftOut(tts.replace("tts_v3", "tts_v2"), ProblemKind.WRONG_VALUE, "profiles.type")
        leftOut(tts.replace("tts_v3", "tts_v3_proxy"), ProblemKind.NOT_IN_BUILD, "profiles.type")
        leftOut("$tts\nport = 70000", ProblemKind.WRONG_VALUE, "profiles.port")
        leftOut("$tts\ntls = false", ProblemKind.NOT_ENCRYPTED, "profiles.tls")
        leftOut("$tts\ndevice_ids = [\"my-node\", \"Not Ok\"]", ProblemKind.WRONG_VALUE, "profiles.device_ids")
        leftOut("$tts\nposition_modes = { a = \"gps\" }", ProblemKind.WRONG_VALUE, "profiles.position_modes.a")
        write("ca.pem", "text")
        leftOut("$tts\nca_file = \"ca.pem\"", ProblemKind.WRONG_VALUE, "profiles.ca_file")
        val certificate = "-----BEGIN CERTIFICATE-----\nAAAA\n-----END CERTIFICATE-----"
        write("ca.pem", "$certificate\n-----BEGIN PRIVATE KEY-----\nBBBB\n-----END PRIVATE KEY-----\n")
        assertEquals(certificate, read("$tts\nca_file = \"ca.pem\"").profiles.single().caCertificate)
        // A key that nobody knows is told, but does no harm
        val unknown = read("$tts\npassword_file = \"x\"\ninstallation_id = \"y\"")
        assertEquals(setOf(ProblemKind.UNKNOWN_KEY, ProblemKind.INSTALLATION_ID), unknown.kinds().toSet())
        assertEquals(1, unknown.profiles.size)
    }

    @Test
    fun severalProfiles() {
        environment["KEY"] = key
        val other = tts.replace("TTN", "Other")
        assertEquals("file:TTN", read("$tts\n$other").value(AppSettings.activeProfile))
        assertEquals("file:Other", read("$tts\n$other\nactive = true").value(AppSettings.activeProfile))
        read("$tts\nactive = true\n$other\nactive = true").run {
            assertProblem(ProblemKind.TWICE, "profiles.active", 14)
            assertEquals("file:TTN", value(AppSettings.activeProfile))
        }
        read("$tts\n$tts").run {
            assertProblem(ProblemKind.TWICE, "profiles.name", 8)
            assertEquals(1, profiles.size)
        }
        assertFalse(AppSettings.activeProfile in read("[app]").values)
    }

    @Test
    fun aChirpStackProfile() {
        val text =
            """
            [[profiles]]
            name = "Own"
            type = "chirpstack_v4"
            host = "192.0.2.1"
            tls = false
            insecure_acknowledged = true
            application_id = "00000000-0000-4000-8000-000000000001"
            device_ids = ["0102030405060708"]
            topic_prefix = "eu/"
            """.trimIndent()
        val bare = read(text)
        assertEquals(emptyList(), bare.problems)
        bare.profiles.single().run {
            assertEquals(1883, port)
            assertFalse(contribute)
            assertNull(secretRef)
        }
        environment["PASSWORD"] = "x"
        val named =
            read(
                "$text\nnetwork_name = \" my-net \"\nusername = \"me\"\npassword_env = \"PASSWORD\"",
            ).profiles.single()
        assertEquals(listOf("my-net", "me", "eu/"), named.run { listOf(networkName, username, topicPrefix) })
        assertTrue(named.contribute && named.secretRef != null)
        read("$text\ncontribute = true").assertProblem(ProblemKind.MISSING, "profiles.network_name", 2)
        read("$text\ntenant_id = \"ttn\"").assertProblem(ProblemKind.UNKNOWN_KEY, "profiles.tenant_id", 10)
    }

    @Test
    fun theCustomEndpointStaysOffWithAFault() =
        runTest {
            environment["TOKEN"] = "abc"
            val text = "[upload]\nconsent = true\n[upload.custom]\nenabled = true\nurl = \"https://example.org/in\"\n"

            fun off(
                text: String,
                kind: ProblemKind,
                key: String,
            ) = read(text).run {
                assertEquals(listOf(kind to "upload.custom.$key"), problems.map { it.kind to it.key }, "$problems")
                assertFalse(value(UploadSettings.customEnabled))
                assertTrue(value(UploadSettings.consent))
            }
            assertNotNull(read(text).endpoint())
            write("a.key", "abc", rights = "rw-r--r--")
            off("${text}auth = \"bearer\"\nsecret_file = \"a.key\"", ProblemKind.SECRET_REFUSED, "secret_file")
            off("${text}auth = \"bearer\"", ProblemKind.WRONG_VALUE, "secret_file")
            off(text.replace("https", "http"), ProblemKind.NOT_ENCRYPTED, "url")
            off(text.replace("https", "ftp"), ProblemKind.WRONG_VALUE, "url")
            off(text.replace("url", "#"), ProblemKind.MISSING, "url")
            off("$text[[upload.custom.headers]]\nname = \"Host\"\nvalue = \"x\"", ProblemKind.WRONG_VALUE, "headers")
            off("$text[[upload.custom.headers]]\nname = \"X\"", ProblemKind.MISSING, "headers.value")
            val format = "format = \"tts_uplink\"\nsend_failing_check = true\n"
            val all = "$text${format}auth = \"bearer\"\nsecret_env = \"TOKEN\"\n"
            read("$all[[upload.custom.headers]]\nname = \"X\"\nvalue_env = \"TOKEN\"").run {
                assertEquals(emptyList(), problems)
                assertEquals(PayloadFormat.TTS_UPLINK, value(UploadSettings.customFormat))
                assertTrue(value(UploadSettings.sendFailingCheck))
                assertEquals(listOf("Bearer abc", "abc"), endpoint()?.headers?.map { it.value.reveal() })
            }
        }

    @Test
    fun anExperimentForEverySession() {
        val found = read("[upload]\nexperiment = \" demo \"")
        assertTrue(found.value(MappingSettings.isExperiment))
        assertEquals("demo", found.value(MappingSettings.experimentName))
    }

    /** Nothing that could be a secret is in the text of a problem. */
    @Test
    fun noProblemTellsASecret() {
        val found = read("$tts\napi_key = \"$key\"\n[upload.custom]\nsecret = \"$key\"\nsecret_file = \"$key\"")
        assertEquals(4, found.problems.size)
        val texts = found.problems.filterNot { it.kind == ProblemKind.SECRET_MISSING }
        assertTrue(texts.none { "NNSXS" in "$it" }, "$texts")
    }

    @Test
    fun theProfilesOfTheFileBesideThoseOfTheUser() =
        runTest {
            environment["KEY"] = key
            val store = MemoryStorage(TestClock()).stores.profiles
            val own = Profile(ProfileId("own"), "Own", NetworkServerType.TTS_V3, "host", 8883)
            store.save(own)

            suspend fun names() =
                store
                    .profiles()
                    .first()
                    .map { it.name }
                    .toSet()
            val both = read("$tts\nposition_modes = { a = \"node\" }\n${tts.replace("TTN", "Other")}")
            both.store(store)
            assertEquals(setOf("Own", "TTN", "Other"), names())
            // The app finds out how two nodes work; the file knows better about the first
            val found = NodeMode(PositionMode.APP, setByUser = false)
            store.update(ProfileId.ofFile("TTN")) { it.copy(positionModes = mapOf("A" to found, "b" to found)) }
            both.store(store)
            val modes =
                store
                    .profiles()
                    .first()
                    .single { it.name == "TTN" }
                    .positionModes
            assertEquals(mapOf("a" to NodeMode(PositionMode.NODE, setByUser = true), "b" to found), modes)
            // What the file no longer says is not taken for a choice of the user
            read(tts).store(store)
            assertEquals(
                mapOf("b" to found),
                store
                    .profiles()
                    .first()
                    .single { it.name == "TTN" }
                    .positionModes,
            )
            // A fault takes no profile away, and neither does a file that cannot be read
            read(tts.replace("eu1.cloud", "x/")).store(store)
            assertEquals(setOf("Own", "TTN"), names())
            read("[").store(store)
            assertEquals(setOf("Own", "TTN"), names())
            reader().read(null, emptyList()).store(store)
            assertEquals(setOf("Own"), names())
        }
}
