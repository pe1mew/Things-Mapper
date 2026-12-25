// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.first
import nl.pe1mew.thingsmapper.testing.exampleItem
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** FDS-1.1 and FDS-1.6: TC-PR-09, TC-PR-23. */
class ProfileServiceTest {
    private val key = Secret("a-long-key")

    private suspend fun MapperBed.stored() = app.profiles.all.first()

    private suspend fun MapperBed.map() {
        prepare()
        app.start()
        pass()
        assertIs<SessionState.Running>(app.sessions.state.value)
    }

    private val form =
        ProfileFieldSpec(
            NetworkServerType.TTS_V3,
            listOf(
                ProfileFieldRule(ProfileField.HOST, DetailLevel.BASIC, presets = listOf("eu1.example", "nam1.example")),
                ProfileFieldRule(ProfileField.TENANT_ID, DetailLevel.BASIC, default = "ttn"),
                ProfileFieldRule(ProfileField.SECRET, DetailLevel.BASIC),
            ),
        )

    @Test
    fun aNewProfileHoldsWhatItsFormStartsWith() =
        onMapper {
            val new = app.profiles.new(form)
            assertEquals(listOf("eu1.example", "ttn", 8883), listOf(new.host, new.tenantId, new.port))
            assertTrue(new.tls && new.contribute && new.sendToCustom)
            assertNotEquals(new.id, app.profiles.new(form).id)
            assertFalse(new.id.isOfFile)
        }

    @Test
    fun theSecretOfAProfileIsKeptApart() =
        onMapper {
            app.profiles.save(profile.copy(secretRef = null), key)
            val stored = stored().single()
            assertEquals(key, app.profiles.secretOf(stored))
            assertEquals(profile, stored.copy(secretRef = profile.secretRef))
            app.profiles.save(stored, Secret("another-key"))
            assertEquals(Secret("another-key"), app.profiles.secretOf(stored().single()))
            assertEquals(1, secrets.names.size)
            app.profiles.save(stored, Secret(""))
            assertNull(stored().single().secretRef)
            assertTrue(secrets.names.isEmpty())
        }

    @Test
    fun aCopyAsksForItsOwnSecret() =
        onMapper {
            prepare()
            app.profiles.duplicate(profile, "Van (copy)")
            val (first, second) = stored()
            assertEquals(profile, first)
            assertEquals(profile.copy(id = second.id, name = "Van (copy)", secretRef = null), second)
            assertNotEquals(profile.id, second.id)
            app.profiles.activate(second.id)
            assertEquals(StartProblem.NO_SECRET, app.start())
        }

    @Test
    fun aProfileGoesWithItsSecretButNotWhileItIsMapped() =
        onMapper {
            map()
            assertEquals(profile.id, app.profiles.running.first())
            assertFalse(app.profiles.delete(profile))
            assertEquals(listOf(profile), stored())
            app.profiles.duplicate(profile, "Other")
            assertTrue(app.profiles.delete(stored().last()))
            app.sessions.stop()
            assertNull(app.profiles.running.first())
            assertTrue(app.profiles.delete(profile))
            assertTrue(stored().isEmpty() && secrets.names.isEmpty())
        }

    @Test
    fun anotherProfileIsUsedAfterTheSessionHasStopped() =
        onMapper {
            map()
            app.profiles.duplicate(profile, "Other")
            val other = stored().last()
            app.profiles.activate(other.id)
            assertIs<SessionState.Idle>(app.sessions.state.value)
            assertEquals(other, app.activeProfile.first())
        }

    /** The table of FDS-1.1. */
    @Test
    fun onlyAnotherConnectionEndsTheSession() =
        onMapper {
            map()
            val own = NodeMode(PositionMode.NODE, setByUser = true)
            val atOnce =
                listOf(
                    profile.copy(name = "Car"),
                    profile.copy(deviceIds = listOf("node-1", "node-2")),
                    profile.copy(allNodes = true, deviceIds = emptyList()),
                    profile.withMode("node-1", own),
                    profile.copy(contribute = false),
                    profile.copy(sendToCustom = false),
                )
            for (new in atOnce) assertFalse(app.profiles.effectOf(new, key).endsSession, "$new")
            val later =
                listOf(
                    profile.copy(host = "other"),
                    profile.copy(port = 1),
                    profile.copy(tls = false),
                    profile.copy(caCertificate = "PEM"),
                    profile.copy(applicationId = "other"),
                    profile.copy(networkName = "net"),
                    profile.copy(topicOverride = "#"),
                    profile.copy(deviceIds = emptyList()),
                )
            for (new in later) assertTrue(app.profiles.effectOf(new, key).endsSession, "$new")
            assertTrue(app.profiles.effectOf(profile, Secret("another-key")).endsSession)

            app.profiles.save(atOnce[1], key)
            pass()
            assertIs<SessionState.Running>(app.sessions.state.value)
            assertEquals(
                listOf("node-1", "node-2"),
                network.links
                    .single()
                    .config
                    ?.topics,
            )
            app.profiles.save(later.first(), key)
            assertIs<SessionState.Idle>(app.sessions.state.value)
            assertFalse(app.profiles.effectOf(profile, Secret("another-key")).endsSession)
        }

    @Test
    fun switchingAnUploadOffGivesUpWhatWaits() =
        onMapper {
            prepare()
            stored.set(UploadSettings.consent, true)
            stores.sessions.start(exampleSession(profile = profile.id.value))
            val waiting = exampleItem(target = TargetId.TTNMAPPER)
            stores.measurements.storeUplink(StoredUplink(exampleMeasurement(), emptyList(), listOf(waiting)))
            assertEquals(SaveEffect(givesUp = 1), app.profiles.effectOf(profile.copy(contribute = false), key))
            assertEquals(SaveEffect(), app.profiles.effectOf(profile, key))
            app.profiles.save(profile.copy(contribute = false), key)
            assertFalse(stored().single().contribute)
            assertEquals(SaveEffect(), app.profiles.effectOf(profile.copy(contribute = false), key))
            assertEquals(0, app.choices.givesUp(UploadChange.Contribute(profile.id, isOn = false)))
        }

    /** The session may find out the mode of a node while the user edits the profile. */
    @Test
    fun whatTheSessionFoundOfANodeStays() =
        onMapper {
            val found = NodeMode(PositionMode.NODE, setByUser = false)
            val chosen = NodeMode(PositionMode.APP, setByUser = true)
            val opened = profile.copy(deviceIds = listOf("one", "two", "three", "gone"))
            prepare(opened)
            for (node in listOf("one", "two", "gone")) stores.profiles.update(opened.id) { it.withMode(node, found) }
            val first = NodeMode(PositionMode.APP, setByUser = false)
            val edited =
                opened
                    .copy(deviceIds = listOf("ONE", "two", "three"))
                    .withMode("two", chosen)
                    .withMode("three", first)
            app.profiles.save(edited, key)
            assertEquals(mapOf("one" to found, "two" to chosen, "three" to first), stored().single().positionModes)
        }

    @Test
    fun theProfilesOfTheFileStayAsTheyAre() =
        onMapper {
            val given = profile.copy(id = ProfileId.ofFile("Van"))
            stores.profiles.save(given)
            assertFalse(app.profiles.delete(given))
            assertFailsWith<IllegalStateException> { app.profiles.save(given, key) }
            assertEquals(listOf(given), stored())
            assertFalse(app.profiles.isChoiceFixed)
            app.profiles.duplicate(given, "Mine")
            assertTrue(app.profiles.delete(stored().last()))
        }

    @Test
    fun theTextsOfTheFormBecomeTheProfile() {
        val texts =
            mapOf(
                ProfileField.HOST to " h ",
                ProfileField.PORT to "1",
                ProfileField.USERNAME to "u",
                ProfileField.APPLICATION_ID to "a",
                ProfileField.TENANT_ID to "t",
                ProfileField.NETWORK_NAME to " my net ",
                ProfileField.TOPIC_PREFIX to "p/",
                ProfileField.TOPIC_OVERRIDE to "o",
            )
        val full = Profile(ProfileId("p"), "", NetworkServerType.TTS_V3, "", 8883).with(texts)
        assertEquals(texts.mapValues { it.value.trim() }, texts.keys.associateWith(full::text))
        assertEquals(full, full.with(emptyMap()))
        val empty = full.copy(tls = false).with(texts.mapValues { " " })
        assertEquals(
            Profile(ProfileId("p"), "", NetworkServerType.TTS_V3, "", 1883, tls = false),
            empty,
        )
        assertEquals("", full.text(ProfileField.SECRET))
    }
}
