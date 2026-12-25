// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.first
import nl.pe1mew.thingsmapper.testing.ScriptedCertificates
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FDS-1.5 and FDS §3.7: TC-PR-07, TC-PR-16. */
class ProfileJsonTest {
    private fun rule(
        field: ProfileField,
        isNeeded: Boolean = false,
        default: String = "",
    ) = ProfileFieldRule(field, DetailLevel.BASIC, isNeeded, default) { text ->
        FieldProblem.ID_FORMAT.takeIf { ' ' in text }
    }

    private val tts =
        ProfileFieldSpec(
            NetworkServerType.TTS_V3,
            listOf(
                rule(ProfileField.HOST, isNeeded = true),
                rule(ProfileField.APPLICATION_ID, isNeeded = true),
                rule(ProfileField.TENANT_ID, default = "ttn"),
                rule(ProfileField.DEVICE_IDS),
                rule(ProfileField.TOPIC_OVERRIDE),
            ),
        )
    private val chirpStack =
        ProfileFieldSpec(
            NetworkServerType.CHIRPSTACK_V4,
            listOf(ProfileField.HOST, ProfileField.USERNAME, ProfileField.NETWORK_NAME, ProfileField.TOPIC_PREFIX)
                .map { rule(it) },
        )
    private val json = ProfileJson(listOf(tts, chirpStack))
    private val mine =
        Profile(
            ProfileId("p1"),
            "Van – 1",
            NetworkServerType.TTS_V3,
            "eu1.example",
            8883,
            caCertificate = ScriptedCertificates.pem("Lab"),
            applicationId = "my-app",
            deviceIds = listOf("node-1", "node-2"),
            positionModes = mapOf("node-2" to NodeMode(PositionMode.NODE, setByUser = true)),
            topicOverride = "v3/#",
            contribute = false,
            sendToCustom = false,
            secretRef = SecretRef("p1"),
        )
    private val lab =
        Profile(
            ProfileId("p2"),
            "Lab",
            NetworkServerType.CHIRPSTACK_V4,
            "10.0.0.1",
            1884,
            tls = false,
            insecureAcknowledged = true,
            username = "me",
            networkName = "lab",
            allNodes = true,
            topicPrefix = "eu868",
        )

    private fun found(text: String) = assertIs<ProfileReading.Found>(json.read(text), text)

    private fun wrong(text: String) = assertIs<ProfileReading.Wrong>(json.read(text), text).members

    /** The shortest file that is right, with [more] members. */
    private fun file(more: String = "") =
        """{"thingsmapper_profile": 1, "type": "tts_v3", "host": "h", "application_id": "a"$more}"""

    @Test
    fun whatIsWrittenComesBack() {
        for (isCompact in listOf(true, false)) {
            val (first, noSecret) = found(json.write(mine, null, isCompact))
            assertEquals(mine.copy(id = first.id, secretRef = null), first)
            assertNull(noSecret)
            val (second, secret) = found(json.write(lab, Secret("a \"key\""), isCompact))
            // Whoever imports it has to accept that himself
            assertEquals(lab.copy(id = second.id, insecureAcknowledged = false), second)
            assertEquals(Secret("a \"key\""), secret)
            assertNotEquals(first.id, second.id)
            assertTrue(mine.id != first.id && !first.id.isOfFile)
        }
        assertFalse('\n' in json.write(mine, null, isCompact = true))
        assertTrue('\n' in json.write(mine, null, isCompact = false))
    }

    @Test
    fun theMembersAreThoseOfTheDesign() {
        val names = checkNotNull(jsonObject(json.write(mine, Secret("k"), isCompact = true))).keys
        val expected =
            "thingsmapper_profile name type host port tls application_id tenant_id topic_override ca_certificate " +
                "device_ids position_modes all_nodes contribute send_to_custom secret"
        assertEquals(expected.split(' '), names.toList())
        assertFalse("secret" in json.write(mine, null, isCompact = true))
        val member = """"position_modes":{"node-2":"node"}"""
        assertContains(json.write(mine, null, isCompact = true), member)
    }

    @Test
    fun whatIsLeftOutIsAsTheFormStarts() {
        val (short, _) = found(file())
        assertEquals(listOf("h", 8883, "ttn"), listOf(short.name, short.port, short.tenantId))
        assertTrue(short.tls && short.contribute && short.sendToCustom && !short.allNodes)
        assertEquals(1883, found(file(""", "tls": false""")).profile.port)
        assertNull(found(file(""", "tenant_id": null""")).profile.tenantId)
        assertNull(found(file(""", "secret": "" """)).secret)
        // Windows puts a mark in front of a text
        assertEquals("h", found("\uFEFF" + file()).profile.host)
    }

    @Test
    fun aNetworkWithoutNameDoesNotContribute() {
        val text = """{"thingsmapper_profile": 1, "type": "chirpstack_v4", "host": "h", "contribute": true"""
        assertFalse(found("$text}").profile.contribute)
        assertTrue(found("""$text, "network_name": "lab"}""").profile.contribute)
    }

    @Test
    fun somethingElseIsNoProfile() {
        val others =
            listOf("", "hello", "[]", "{}", """{"thingsmapper_profile": "x"}""", """{"thingsmapper_profile": 0}""")
        for (text in others + file(""", "name": "${"x".repeat(70_000)}"""")) {
            assertEquals(ProfileReading.NoProfile, json.read(text), text.take(40))
        }
        assertEquals(ProfileReading.Newer, json.read("""{"thingsmapper_profile": 2}"""))
        assertEquals(listOf("type"), wrong("""{"thingsmapper_profile": 1}"""))
    }

    @Test
    fun aKindThatThisBuildLacksIsNamed() {
        val proxy = """{"thingsmapper_profile": 1, "type": "tts_v3_proxy", "host": "h"}"""
        assertEquals(ProfileReading.NotInBuild("tts_v3_proxy"), json.read(proxy))
        val long = """{"thingsmapper_profile": 1, "type": "${"x".repeat(100)}"}"""
        assertEquals(ProfileReading.NotInBuild("x".repeat(40)), json.read(long))
    }

    @Test
    fun nothingWrongIsTakenOver() {
        assertEquals(
            listOf("host", "application_id"),
            wrong("""{"thingsmapper_profile": 1, "type": "tts_v3"}"""),
        )
        val mistakes =
            mapOf(
                "tenant_id" to listOf("\"a b\"", "{}"),
                "name" to listOf("\"a\\nb\""),
                "port" to listOf("0", "65536", "\"x\""),
                "tls" to listOf("\"no\"", "1"),
                "contribute" to listOf("\"no\""),
                "all_nodes" to listOf("2"),
                "send_to_custom" to listOf("[]"),
                "device_ids" to listOf("\"node-1\"", "[\"a b\"]", "[\"\"]", "[{}]"),
                "position_modes" to listOf("[]", "{\"a\": \"car\"}", "{\"a b\": \"app\"}", "{\"a\": 1}"),
                "topic_override" to listOf("\"a\\u0000\""),
                "ca_certificate" to listOf("\"hello\""),
                "secret" to listOf("{}"),
            )
        for ((member, values) in mistakes) {
            for (value in values) assertEquals(listOf(member), wrong(file(""", "$member": $value""")), value)
        }
    }

    @Test
    fun aNodeIsTakenOnce() {
        val nodes = found(file(""", "device_ids": ["a", "A", "b"], "position_modes": {"b": "app"}""")).profile
        assertEquals(listOf("a", "b"), nodes.deviceIds)
        assertEquals(NodeMode(PositionMode.APP, setByUser = true), nodes.modeOf("b"))
    }

    /** Neither an id of the installation nor anything else that the app does not know has an effect. */
    @Test
    fun whatIsNotKnownIsLeftAlone() {
        val with = found(file(""", "installation_id": "other", "id": "other", "username": "other"""")).profile
        assertEquals(found(file()).profile.copy(id = with.id), with)
    }

    @Test
    fun onlyTheCertificatesOfAFileAreKept() {
        val one = ScriptedCertificates.pem("One")
        val two = ScriptedCertificates.pem("Two")
        val key = "-----BEGIN PRIVATE KEY-----\nAAAA\n-----END PRIVATE KEY-----"
        assertEquals("$one\n$two", certificatesIn("Subject: x\n$one\n$key\n$two\n"))
        assertNull(certificatesIn(key))
        assertNull(certificatesIn("-----BEGIN CERTIFICATE-----\nAAAA"))
    }

    @Test
    fun theKeyGoesAlongOnlyByChoice() =
        onMapper {
            prepare()
            assertFalse("a-long-key" in app.profiles.export(profile))
            assertContains(app.profiles.export(profile, withKey = true), "a-long-key")
            assertFalse("a-long-key" in app.profiles.export(profile, isCompact = true))
            val texts = app.profiles.export(profile, withKey = true)
            assertFalse("id-1" in texts)
            val (new, secret) = assertIs<ProfileReading.Found>(app.profiles.read(texts))
            assertEquals(Secret("a-long-key"), secret)
            assertEquals(
                1,
                app.profiles.all
                    .first()
                    .size,
            )
            app.profiles.save(new, checkNotNull(secret))
            assertEquals(
                secret,
                app.profiles.secretOf(
                    app.profiles.all
                        .first()
                        .last(),
                ),
            )
        }

    @Test
    fun theOwnerOfTheFileKeepsItsProfile() =
        onMapper {
            val given = profile.copy(id = ProfileId.ofFile("Van"))
            assertFailsWith<IllegalStateException> { app.profiles.export(given, withKey = true) }
        }
}
