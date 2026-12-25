// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.KeyAnswer
import nl.pe1mew.thingsmapper.core.KeyLookup
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.ParseError
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.ParsedUplink
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SessionState
import nl.pe1mew.thingsmapper.core.UploadSettings
import java.util.Collections
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** SCR-07 and SCR-08 on the whole application: TC-PR-04, 05, 09, 11, 14, 15, 19, 20, 21, 23. */
@OptIn(ExperimentalTestApi::class)
class ProfilesTest : MapperOnScreen() {
    private val desk = DpSize(1000.dp, 900.dp)
    private val eu = "eu1.cloud.thethings.network"
    private val nam = "nam1.cloud.thethings.network"

    /** In the known form, and of nobody. */
    private val key = "NNSXS." + "A".repeat(39) + "." + "B".repeat(52)
    private val full = van.copy(host = eu, applicationId = "my-app", tenantId = "ttn")
    private val lookups: MutableList<Pair<String, String>> = Collections.synchronizedList(mutableListOf())

    private fun mine(canRead: Boolean = true) =
        KeyAnswer.Application(
            mapOf(ProfileField.APPLICATION_ID to "my-app", ProfileField.TENANT_ID to "ttn"),
            canRead,
        )

    private fun answers(answer: (host: String) -> KeyAnswer) {
        network.lookup =
            KeyLookup { host, key ->
                lookups += host to key.reveal()
                answer(host)
            }
    }

    private fun stored(): List<Profile> = runBlocking { stores.profiles.profiles().first() }

    private fun secretOf(profile: Profile) = runBlocking { profile.secretRef?.let { secrets.get(it) }?.reveal() }

    private fun ComposeUiTest.field(label: String): SemanticsNodeInteraction =
        onNode(hasSetTextAction() and hasText(label))

    private fun ComposeUiTest.click(text: String) = onNodeWithText(text).performClick()

    private fun ComposeUiTest.toggle(text: String) = onNode(isToggleable() and hasText(text)).performScrollTo()

    private fun ComposeUiTest.awaitGone(text: String) = waitUntil(timeoutMillis = LONG) { !has(text) }

    private fun onProfiles(test: ComposeUiTest.() -> Unit) =
        onScreen(size = desk) {
            click("Profiles")
            await("Add profile")
            test()
        }

    private fun ComposeUiTest.edit(name: String = "Van") {
        choose(name, "Edit")
        await("Edit profile")
    }

    private fun ComposeUiTest.choose(
        name: String,
        action: String,
    ) {
        awaitNamed("More actions for $name")
        press("More actions for $name")
        click(action)
    }

    /** The user pastes the key and nothing else. */
    @Test
    fun thePastedKeyFillsInTheRest() {
        answers { mine() }
        onProfiles {
            await("There are no profiles yet")
            click("Add profile")
            await("Still to fill in: API key, Application id")
            onNodeWithText("Save").assertIsNotEnabled()
            onNodeWithText("Test connection").assertIsNotEnabled()
            field("API key").performTextInput(key)
            await("Key of application my-app — may read uplinks")
            assertEquals(listOf(eu to key), lookups)
            field("Application id").assertTextContains("my-app")
            field("Tenant id").assertTextContains("ttn")
            assertFalse(has("Still to fill in"))
            click("Save")
            await("no node yet")
        }
        val new = stored().single()
        assertEquals("my-app", new.name)
        assertEquals(listOf(eu, 8883, "my-app", "ttn"), listOf(new.host, new.port, new.applicationId, new.tenantId))
        assertEquals(key, secretOf(new))
        assertTrue(new.tls && new.contribute)
    }

    @Test
    fun aKeyThatCannotReadSaysWhatToDo() {
        answers { mine(canRead = false) }
        onProfiles {
            click("Add profile")
            field("API key").performTextInput(key)
            await("may not read uplinks. Add the right")
            field("Application id").assertTextContains("my-app")
            onNodeWithText("Save").assertIsEnabled()
        }
    }

    /** ADR-0011: the key is never tried on another server, and goes to one only when the user says so. */
    @Test
    fun anUnknownKeyGoesToAnotherServerOnlyByChoice() {
        answers { if (it == nam) mine() else KeyAnswer.Unknown }
        onProfiles {
            click("Add profile")
            field("API key").performTextInput(key)
            await("$eu does not know this key")
            assertEquals(listOf(eu to key), lookups)
            onNodeWithText("Look up this key on $nam").performScrollTo().performClick()
            await("Key of application my-app")
            assertEquals(listOf(eu to key, nam to key), lookups)
            field("Host").assertTextContains(nam)
        }
    }

    /** Half of a typed address may be the server of somebody else. */
    @Test
    fun theKeyDoesNotGoToAnAddressThatIsBeingTyped() {
        answers { mine() }
        onProfiles {
            click("Add profile")
            field("Host").performTextReplacement("lora.example")
            field("API key").performTextInput(key)
            await("Key of application")
            assertEquals(listOf("lora.example" to key), lookups)
            field("Host").performTextInput(".org")
            await("Look up this key on lora.example.org")
            Thread.sleep(700)
            waitForIdle()
            assertEquals(1, lookups.size)
            click("Look up this key on lora.example.org")
            await("Key of application")
            assertEquals("lora.example.org" to key, lookups.last())
            field("API key").performTextClearance()
            awaitGone("Key of application")
        }
    }

    @Test
    fun withoutAnAnswerTheUserTriesAgainOrFillsItIn() {
        var isUp = false
        answers { if (isUp) mine() else KeyAnswer.NoAnswer }
        onProfiles {
            click("Add profile")
            field("API key").performTextInput(key)
            await("$eu could not be asked")
            isUp = true
            click("Try again")
            await("Key of application my-app")
            assertEquals(2, lookups.size)
        }
    }

    @Test
    fun aKeyThatIsNotWholeIsNotSentButMayBeSaved() {
        answers { mine() }
        onProfiles {
            click("Add profile")
            field("API key").performTextInput(key.dropLast(1))
            await("The key is too short or too long")
            field("Application id").performTextInput("my-app")
            Thread.sleep(700)
            waitForIdle()
            assertTrue(lookups.isEmpty())
            click("Save")
            await("no node yet")
        }
        assertEquals(key.dropLast(1), secretOf(stored().single()))
    }

    /** TC-PR-15. */
    @Test
    fun theUsernameOfTheConsoleFillsTwoFields() =
        onProfiles {
            click("Add profile")
            field("Application id").performTextInput("other@acme")
            waitUntil(timeoutMillis = LONG) { !has("other@acme") }
            field("Application id").assertTextContains("other")
            field("Tenant id").assertTextContains("acme")
        }

    /** Else half of the tenant would be taken for all of it. */
    @Test
    fun typedTextIsNotTakenApart() =
        onProfiles {
            click("Add profile")
            for (letter in "other@acme") {
                field("Application id").performTextInput("$letter")
                waitForIdle()
            }
            field("Application id").assertTextContains("other@acme")
            field("Tenant id").assertTextContains("ttn")
        }

    /** TC-PR-11, and nobody is asked about a key that was linked before. */
    @Test
    fun theKeyOfAStoredProfileIsHiddenAgainEveryTime() {
        answers { mine() }
        prepare(full)
        runBlocking { secrets.put(SecretRef("key"), Secret(key)) }
        onProfiles {
            repeat(2) {
                edit()
                field("API key").performScrollTo()
                awaitHidden(true)
                press("Show")
                awaitHidden(false)
                press("Hide")
                awaitHidden(true)
                press("Show")
                awaitHidden(false)
                Thread.sleep(700)
                waitForIdle()
                assertTrue(lookups.isEmpty())
                press("Back")
                await("Add profile")
            }
        }
    }

    private fun ComposeUiTest.awaitHidden(isHidden: Boolean) =
        waitUntil(timeoutMillis = LONG) {
            field("API key").fetchSemanticsNode().config[SemanticsProperties.IsPasswordObfuscated] == isHidden
        }

    /** TC-PR-04. */
    @Test
    fun aFieldThatIsNotRightCannotBeSaved() {
        prepare(full)
        onProfiles {
            edit()
            onNodeWithText("Save").assertIsEnabled()
            field("Application id").performTextReplacement("My App")
            onNodeWithText("Save").assertIsNotEnabled()
            // Not while it is being typed
            assertFalse(has("Small letters, digits"))
            field("Name").performTextReplacement("Car")
            await("Small letters, digits and single hyphens")
            field("Application id").performTextReplacement(" my-app-2 ")
            click("Save")
            await("Add profile")
        }
        val now = stored().single()
        assertEquals(listOf("Car", "my-app-2", "ttn"), listOf(now.name, now.applicationId, now.tenantId))
        assertEquals("a-long-key", secretOf(now))
    }

    /** TC-PR-05. */
    @Test
    fun withoutEncryptionTheUserIsAskedFirst() {
        prepare(full)
        onProfiles {
            await("encrypted · 1 node")
            edit()
            toggle("TLS").assertIsOn().performClick()
            await("Connect without encryption?")
            click("Cancel")
            toggle("TLS").assertIsOn()
            assertTrue(has("port 8883"))
            toggle("TLS").performClick()
            click("Do not encrypt")
            toggle("TLS").assertIsOff()
            click("Save")
            await("not encrypted · 1 node")
            assertEquals(1883, stored().single().port)
            assertTrue(stored().single().insecureAcknowledged)
            edit()
            toggle("TLS").performClick()
            await("port 8883")
            click("Save")
            await("Add profile")
        }
        assertEquals(full, stored().single())
    }

    private val chirpStack =
        Profile(
            ProfileId("p2"),
            "Lab",
            NetworkServerType.CHIRPSTACK_V4,
            "chirpstack.lab.example",
            8883,
            applicationId = "11111111-2222-3333-4444-555555555555",
            deviceIds = listOf("70b3d57ed0000001"),
            contribute = false,
        )

    /** TC-PR-21. */
    @Test
    fun aNetworkOfOnesOwnContributesOnlyWithAName() {
        runBlocking { stores.profiles.save(chirpStack) }
        onProfiles {
            edit("Lab")
            onNodeWithText("First fill in the network name").performScrollTo().performClick()
            field("Network name").performTextInput(" my-net ")
            awaitGone("First fill in the network name")
            toggle("Contribute to ttnmapper.org").assertIsOff().performClick()
            click("Save")
            await("Add profile")
            with(stored().single()) { assertEquals("my-net" to true, networkName to contribute) }
            edit("Lab")
            field("Network name").performTextClearance()
            await("First fill in the network name")
            click("Save")
            await("Add profile")
            with(stored().single()) { assertEquals(null to false, networkName to contribute) }
        }
    }

    @Test
    fun aNewProfileOfAnotherServerHasItsOwnForm() =
        onProfiles {
            click("Add profile")
            await("New profile")
            press("Choose")
            await(nam)
            click(nam)
            field("Host").assertTextContains(nam)
            onNode(isList).performClick()
            await("ChirpStack v4")
            click("ChirpStack v4")
            await("Still to fill in: Host, Application id")
            field("Password").assertExists()
            assertFalse(has("Tenant id"))
        }

    private val isList = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.DropdownList)

    private fun ComposeUiTest.hear(
        node: String,
        position: NodePosition,
    ) {
        val ids = DeviceIds("my-app", node, null)
        val uplink =
            ParsedUplink(ids, clock.now(), clock.now(), RadioParams(), listOf(heard()), position, fCnt = ++count)
        network.links.last().deliver(network.adapter.message(node, ParseResult.Parsed(uplink), clock.now()))
    }

    private val withGps = NodePosition.Found(52.0912, 5.1180, satellites = 9)
    private val without = NodePosition.Missing(NoPositionReason.NO_FIELDS)

    /** TC-PR-15, TC-PR-20: only what is chosen is saved, with the position that fits. */
    @Test
    fun theTestOffersTheNodesItHears() {
        prepare(full.copy(deviceIds = listOf("silent-1", "parking-7")))
        onProfiles {
            edit()
            click("Test connection")
            await("Find the server")
            waitUntil(timeoutMillis = LONG) { network.links.isNotEmpty() }
            onNodeWithText("Choose a node").assertIsNotEnabled()
            hear("mapper-01", without)
            hear("tracker-7", withGps)
            hear("parking-7", without)
            await("Nodes heard")
            await("sends its own position · 9 sat")
            click("mapper-01")
            click("tracker-7")
            await("Use 3 nodes")
            click("parking-7")
            await("Use 2 nodes")
            assertEquals(listOf("silent-1", "parking-7"), stored().single().deviceIds)
            click("Use 2 nodes")
            await("Edit profile")
            click("Save")
            await("encrypted · 3 nodes")
        }
        val now = stored().single()
        assertEquals(listOf("silent-1", "mapper-01", "tracker-7"), now.deviceIds)
        assertEquals(listOf(null, PositionMode.APP, PositionMode.NODE), now.deviceIds.map { now.modeOf(it)?.mode })
        assertFalse(now.positionModes.values.any { it.setByUser })
    }

    @Test
    fun theUserChoosesWhosePositionANodeTakes() {
        prepare(full.copy(deviceIds = emptyList()))
        onProfiles {
            click("Choose a node")
            await("Test connection")
            waitUntil(timeoutMillis = LONG) { network.links.isNotEmpty() }
            hear("tracker-7", withGps)
            await("sends its own position · 9 sat")
            click("sends its own position · 9 sat")
            await("Where do the points of tracker-7 go?")
            await("Last message: 52.09120, 5.11800 · 9 sat")
            await("Chosen by the app from the messages")
            click("This computer’s position")
            awaitGone("Chosen by the app from the messages")
            click("Done")
            await("takes this computer’s position")
            click("tracker-7")
            // Opened to choose a node, and so it is saved at once
            click("Use 1 node")
            await("encrypted · 1 node")
        }
        val mode = stored().single().modeOf("tracker-7")
        assertEquals(PositionMode.APP to true, mode?.mode to mode?.setByUser)
    }

    private fun ComposeUiTest.step(
        name: String,
        state: String,
    ) = waitUntil(timeoutMillis = LONG) {
        onAllNodes(hasText(name) and hasStateDescription(state)).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun theTestSaysWhereItWentWrong() {
        prepare(full)
        onProfiles {
            edit()
            click("Test connection")
            step("Subscribe", "done")
            step("Uplink received", "busy")
            network.links
                .last()
                .state.value = LinkState.Failed(LinkError.SubscriptionRefused)
            await("The server refused access to the messages")
            step("Sign in", "done")
            step("Subscribe", "failed")
            step("Uplink received", "waiting")
            click("Test again")
            step("Uplink received", "busy")
            assertEquals(2, network.links.size)
            assertFalse(has("The server refused access"))
            val strange = ParseResult.Error(ParseError.CHIRPSTACK_V3, "")
            network.links.last().deliver(network.adapter.message("x", strange, clock.now()))
            await("These are messages of ChirpStack v3")
        }
    }

    @Test
    fun withoutEncryptionTheTestHasNoStepForIt() {
        prepare(full.copy(tls = false, port = 1883, insecureAcknowledged = true))
        onProfiles {
            edit()
            click("Test connection")
            step("Subscribe", "done")
            assertFalse(has("TLS"))
        }
    }

    @Test
    fun aNodeIsAddedAndRemovedByHand() {
        prepare(full)
        onProfiles {
            edit()
            onNodeWithText("Add a node").performScrollTo().performClick()
            await("Id of the node")
            onNodeWithText("Add").assertIsNotEnabled()
            field("Id of the node").performTextInput("No Id")
            await("Small letters")
            onNodeWithText("Add").assertIsNotEnabled()
            field("Id of the node").performTextReplacement("node-2")
            click("Add")
            await("node-2")
            // Once is enough
            onNodeWithText("Add a node").performScrollTo().performClick()
            field("Id of the node").performTextInput("node-2")
            click("Add")
            awaitGone("Id of the node")
            press("Remove node-1")
            toggle("All nodes of the application that send their own position").performClick()
            click("Save")
            await("all nodes with a position")
        }
        assertEquals(listOf("node-2") to true, stored().single().run { deviceIds to allNodes })
    }

    /** A key is shown only once in the console: a slip must not lose it. */
    @Test
    fun leavingAsksBeforeWhatWasTypedGetsLost() {
        prepare(full)
        onProfiles {
            edit()
            back.backCompleted()
            await("Add profile")
            edit()
            field("Name").performTextInput("x")
            press("Back")
            await("Discard your changes?")
            click("Keep editing")
            await("Edit profile")
            press("Back")
            click("Discard")
            await("Add profile")
        }
        assertEquals(listOf(full), stored())
    }

    private fun ComposeUiTest.map() {
        awaitNamed("Van, ready")
        click("Start mapping")
        awaitNamed("Van, connected")
        click("Profiles")
        await("Add profile")
    }

    /** TC-PR-09, TC-PR-23. */
    @Test
    fun theProfileOfASessionIsHeld() {
        prepare(full)
        onScreen(size = desk) {
            map()
            choose("Van", "Duplicate")
            await("Van (copy)")
            await("The key of this profile is missing")
            awaitNamed("More actions for Van")
            press("More actions for Van")
            await("Delete")
            onNodeWithText("Delete").assertIsNotEnabled()
            back.backCompleted()
            waitForIdle()
            onNode(hasText("Van (copy)") and hasText("TTS")).performClick()
            await("Stop mapping and change to Van (copy)?")
            click("Cancel")
            assertIs<SessionState.Running>(app.sessions.state.value)
            onNode(hasText("Van (copy)") and hasText("TTS")).performClick()
            click("Stop and change")
            waitUntil(timeoutMillis = LONG) { app.sessions.state.value is SessionState.Idle }
            waitUntil(timeoutMillis = LONG) { runBlocking { app.activeProfile.first() }?.name == "Van (copy)" }
            onNode(hasText("Van (copy)") and hasText("TTS")).assertIsSelected()
            choose("Van", "Delete")
            await("Delete Van?")
            click("Delete")
            waitUntil(timeoutMillis = LONG) { stored().size == 1 }
        }
        assertNull(stored().single().secretRef)
        assertTrue(secrets.names.isEmpty())
    }

    @Test
    fun aNodeIsAddedWithoutStoppingAndAnotherServerIsNot() {
        prepare(full)
        onScreen(size = desk) {
            map()
            edit()
            onNodeWithText("Add a node").performScrollTo().performClick()
            field("Id of the node").performTextInput("node-2")
            click("Add")
            click("Save")
            await("2 nodes")
            waitUntil(timeoutMillis = LONG) {
                network.links
                    .single()
                    .config
                    ?.topics == listOf("node-1", "node-2")
            }
            assertIs<SessionState.Running>(app.sessions.state.value)
            edit()
            field("Host").performTextReplacement(nam)
            click("Save")
            await("Stop mapping and save?")
            click("Cancel")
            assertEquals(eu, stored().single().host)
            click("Save")
            click("Stop and save")
            await("Add profile")
        }
        assertEquals(nam, stored().single().host)
        assertIs<SessionState.Idle>(app.sessions.state.value)
    }

    @Test
    fun theMapLeadsToWhatIsMissing() {
        onScreen(size = desk) {
            await("Add a profile to start mapping")
            click("Add profile")
            await("New profile")
            press("Back")
            prepare(full.copy(deviceIds = emptyList()))
            click("Map")
            await("Choose your node")
            click("Choose a node")
            await("Find the server")
            press("Back")
            prepare(full)
            runBlocking { secrets.delete(SecretRef("key")) }
            click("Map")
            await("Start mapping")
            click("Start mapping")
            await("The key of this profile is missing")
            click("Enter the key")
            await("Still to fill in: API key")
        }
    }

    @Test
    fun aProfileOfTheFileCanOnlyBeCopied() {
        runBlocking { stores.profiles.save(full.copy(id = ProfileId.ofFile("Van"), secretRef = null)) }
        onProfiles {
            await("set by the settings file")
            assertFalse(has("Enter the key"))
            press("More actions for Van")
            await("Duplicate")
            assertFalse(has("Edit") || has("Delete") || has("Export") || has("Show QR code"))
            click("Duplicate")
            await("Enter the key")
        }
    }

    @Test
    fun theOwnerOfTheKioskHasChosenTheProfile() =
        inLanguage("en") {
            runComposeUiTest {
                val rows = listOf(ProfileRow(van, isActive = true), ProfileRow(van.copy(ProfileId("p2"), "Bike")))
                setContent {
                    ThingsTheme(isDark = false) {
                        val place = ScreenPlace(AppLayout.PHONE, PaddingValues()) {}
                        ProfileList(ProfilesState(rows, isChoiceFixed = true), {}, place)
                    }
                }
                onNode(isSelectable() and hasText("Bike")).assertIsNotEnabled()
                assertTrue(has("The settings file has chosen the profile"))
            }
        }

    /** FDS-12.2: nothing works unseen. */
    @Test
    fun whatIsNotAsUsualIsShown() {
        prepare(full.copy(port = 1234, caCertificate = "PEM"))
        runBlocking { settings.set(UploadSettings.customEnabled, true) }
        onProfiles {
            edit()
            field("Port").performScrollTo().assertTextContains("1234")
            // It could not be read, but is still what the profile has
            await("This certificate cannot be read")
            onAllNodesWithText("Remove").onLast().performScrollTo().performClick()
            awaitGone("This certificate cannot be read")
            toggle("Send to my server").assertIsOn().performClick()
            click("Save")
            await("Add profile")
        }
        assertEquals(null to false, stored().single().run { caCertificate to sendToCustom })
    }

    @Test
    fun theUsualIsFoldedAway() {
        prepare(full)
        onProfiles {
            edit()
            assertFalse(has("Send to my server"))
            onAllNodesWithText("Port").fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
            onNodeWithText("More options").performScrollTo().performClick()
            field("Port").assertTextContains("8883")
        }
    }
}
