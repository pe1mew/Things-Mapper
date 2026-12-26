// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.KeyAnswer
import nl.pe1mew.thingsmapper.core.KeyLookup
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.OnboardingStep
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.ParsedUplink
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.testing.ScriptedNetwork
import nl.pe1mew.thingsmapper.ui.resources.contribute
import nl.pe1mew.thingsmapper.ui.resources.copy
import java.util.Collections
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** The steps of the first start: TC-SO-01, TC-SO-08, TC-SE-10 and TC-PO-18. */
@OptIn(ExperimentalTestApi::class)
class OnboardingTest : MapperOnScreen() {
    private val eu = "eu1.cloud.thethings.network"

    /** In the known form, and of nobody. */
    private val key = "NNSXS." + "A".repeat(39) + "." + "B".repeat(52)
    private val application = "11111111-2222-3333-4444-555555555555"
    private val size = DpSize(360.dp, 740.dp)
    private val withGps = NodePosition.Found(52.0912, 5.1180, satellites = 9)
    private val without = NodePosition.Missing(NoPositionReason.NO_FIELDS)
    private var nothingYet = Rights(LocationRight.OPEN, isLocationOn = true, canAskNotifications = true)
    private val questions: MutableList<String> = Collections.synchronizedList(mutableListOf())

    /** Its user allows everything. */
    private val phone =
        object : PhoneRights {
            override val rights = MutableStateFlow(nothingYet)

            override suspend fun askLocation() {
                questions += "location"
                rights.update { it.copy(location = LocationRight.PRECISE) }
            }

            override suspend fun askNotifications(): Boolean {
                questions += "notifications"
                rights.update { it.copy(canAskNotifications = false) }
                return true
            }

            override fun openAppSettings() = Unit

            override fun openLocationSettings() = Unit
        }

    @BeforeTest
    fun firstStart() {
        isFirstStart = true
        network.lookup =
            KeyLookup { _, secret ->
                val fields = mapOf(ProfileField.APPLICATION_ID to "my-app", ProfileField.TENANT_ID to "ttn")
                if (secret.reveal() == key) KeyAnswer.Application(fields, canReadUplinks = true) else KeyAnswer.Unknown
            }
    }

    private fun onPhone(test: ComposeUiTest.() -> Unit) {
        rights = phone
        platform = "android"
        // A phone chooses its own receiver by itself
        runBlocking {
            settings.set(ReceiverSettings.source, "position-fake")
            settings.set(ReceiverSettings.port, "/dev/one")
        }
        onScreen(size = size, test = test)
    }

    private fun stored(): List<Profile> = runBlocking { stores.profiles.profiles().first() }

    private fun step() = settings.observe(AppSettings.onboarding).value

    private fun ComposeUiTest.field(label: String): SemanticsNodeInteraction =
        awaitNode(hasSetTextAction() and hasText(label))

    private fun ComposeUiTest.toNetworks() {
        click("Get started")
        await("You decide what leaves")
        click("Continue")
        await("Where does your node send its data?")
    }

    private fun ComposeUiTest.toListening() {
        toNetworks()
        click("The Things Network")
        await("Get an API key")
        copied = " $key\n"
        click("Paste")
        await("Now let your node send")
        await("Connected to $eu, encrypted")
    }

    private fun hear(
        node: String,
        position: NodePosition = without,
        from: ScriptedNetwork = network,
    ) {
        val ids = DeviceIds("my-app", node, null)
        val uplink =
            ParsedUplink(ids, clock.now(), clock.now(), RadioParams(), listOf(heard()), position, fCnt = ++count)
        from.links.last().deliver(from.adapter.message(node, ParseResult.Parsed(uplink), clock.now()))
    }

    /** From the first start to a session with one press after the last step. */
    @Test
    fun leadsToAMapThatIsReadyToStart() =
        onPhone {
            await("See how far your LoRaWAN network reaches")
            await("Step 1 of 4")
            // Nothing of the application behind it: neither the map nor the position
            assertFalse(isNamed("Start"))
            toNetworks()
            await("Step 3 of 4")
            click("The Things Network")
            click("Open the console")
            assertEquals(listOf("https://$eu/console/"), visited)
            copied = " $key\n"
            click("Paste")
            await("Now let your node send")
            await("Key of application my-app")
            await("Listening · 0:0")
            // Kept already: the console shows the key only once
            val kept = stored().single()
            assertEquals(listOf("my-app", eu, emptyList<String>()), listOf(kept.name, kept.host, kept.deviceIds))
            assertEquals(key, runBlocking { secrets.get(checkNotNull(kept.secretRef)) }?.reveal())
            await("Continue, choose the node later")
            hear("mapper-01")
            hear("parking-7")
            await("Is yours not here?")
            click("mapper-01")
            click("Use 1 node")
            await("Step 4 of 4")
            await("Precise location")
            assertEquals(emptyList(), questions)
            click("Allow location")
            await("Ready to map")
            await("Take mapper-01 with you and press Start.")
            assertEquals(listOf("location", "notifications"), questions)
            assertEquals(OnboardingStep.DONE, step())
            assertEquals(listOf("mapper-01"), stored().single().deviceIds)
            press("Start")
            awaitNamed("Stop")
            assertFalse(has("Ready to map"))
        }

    /** REQ-F-081: *No* until the user says otherwise. */
    @Test
    fun nothingIsContributedWithoutAYes() =
        onPhone {
            val consent = app.settings.observe(UploadSettings.consent)
            click("Get started")
            onNodeWithText("No, keep everything here").assertIsSelected()
            assertFalse(consent.value)
            click("Yes, send my points")
            waitUntil(timeoutMillis = LONG) { consent.value }
            click("No, keep everything here")
            waitUntil(timeoutMillis = LONG) { !consent.value }
            click("Read the privacy page")
            await("What stays with you")
            press("Close")
            press("Back")
            await("What you need")
        }

    /** TC-SE-10. */
    @Test
    fun aNodeWithGpsNeedsNoLocation() =
        onPhone {
            toListening()
            hear("tracker-7", withGps)
            await("sends its own position · 9 sat")
            click("tracker-7")
            click("Use 1 node")
            await("Notifications")
            assertFalse(has("Precise location"))
            click("Allow notifications")
            await("Ready to map")
            assertFalse(has("with you"))
            assertEquals(listOf("notifications"), questions)
        }

    @Test
    fun theStepsCanBeSkipped() =
        onPhone {
            toNetworks()
            click("Skip for now")
            click("Go on without")
            await("Add profile")
            assertFalse(has("Ready to map"))
            assertEquals(OnboardingStep.DONE to 0, step() to stored().size)
        }

    @Test
    fun theNodeCanBeTypedOrChosenLater() =
        onPhone {
            toListening()
            click("Enter the node id by hand")
            await("Id of the node")
            onNode(hasSetTextAction()).performTextInput("mapper-02")
            click("Add")
            await("Step 4 of 4")
            assertEquals(listOf("mapper-02"), stored().single().deviceIds)
            press("Back")
            await("Now let your node send")
            click("Continue, choose the node later")
            click("Allow location")
            await("Ready to map")
        }

    /** Back at the key there is a way on without pasting it again. */
    @Test
    fun theStoredKeyIsNotAskedAgain() =
        onPhone {
            toListening()
            press("Back")
            await("Get an API key")
            click("Continue")
            await("Connected to $eu")
            assertEquals(1, stored().size)
            assertEquals(2, network.links.size)
        }

    @Test
    fun aKeyThatIsUnknownStays() =
        onPhone {
            toNetworks()
            click("The Things Network")
            copied = key.replace('A', 'C')
            click("Paste")
            await("$eu does not know this key")
            assertEquals(OnboardingStep.SERVER to 0, step() to stored().size)
        }

    /** TC-SO-08: what was filed in is there again, the key is not. */
    @Test
    fun aLoginGoesOnAfterTheEndOfTheProcess() {
        onPhone {
            click("Get started")
            click("Yes, send my points")
            click("Continue")
            click("ChirpStack")
            await("Your ChirpStack server")
            onNodeWithText("Connect").assertIsNotEnabled()
            field("Host").performTextInput("lora.example")
            field("Application id").performTextInput(application)
            field("Password").performTextInput("not-to-be-kept")
            await("Without a name nothing is sent")
            waitUntil(timeoutMillis = LONG) {
                application in settings.observe(AppSettings.onboardingDraft).value
            }
            assertFalse("not-to-be-kept" in settings.observe(AppSettings.onboardingDraft).value)
        }
        onPhone {
            await("Your ChirpStack server")
            field("Application id").assertTextContains(application)
            field("Host").assertTextContains("lora.example")
            broker.atConnect = LinkState.Failed(LinkError.NotAuthorised)
            click("Connect")
            await("The server refused the key or the username")
            assertEquals(0, stored().size)
            broker.atConnect = LinkState.Connected
            click("Connect")
            await("Application $application")
            val kept = stored().single()
            assertEquals(listOf<Any>("lora.example", false), listOf(kept.host, kept.contribute))
        }
        // It listens again, with the profile that is there already
        onPhone {
            await("Connected to lora.example, encrypted")
            hear("0011223344556677", from = broker)
            await("0011223344556677")
            assertEquals(1, stored().size)
            waitUntil(timeoutMillis = LONG) { settings.observe(AppSettings.onboardingDraft).value.isEmpty() }
        }
    }

    /** Whoever had the app before there were steps. */
    @Test
    fun anInstallationThatIsUsedHasNoSteps() {
        prepare()
        onPhone {
            awaitNamed("Start")
            assertFalse(has("Get started") || has("Ready to map"))
            assertEquals(OnboardingStep.DONE, step())
        }
    }

    @Test
    fun theKioskHasNoSteps() = onScreen(isKiosk = true) { await("Start") }

    /** TC-PO-18: a computer asks where the position comes from. */
    @Test
    fun aComputerAsksForTheSource() =
        onScreen(size = DpSize(1000.dp, 760.dp)) {
            await("What you need")
            click("Get started")
            await("leaves this computer")
            click("Continue")
            click("Skip for now")
            await("Where does the position come from?")
            await("Step 4 of 4")
            click("Fixed position")
            field("Latitude").performTextInput("52.5")
            field("Longitude").performTextInput("5.25")
            click("Use this position")
            val source = settings.observe(ReceiverSettings.source)
            waitUntil(timeoutMillis = LONG) { source.value == ReceiverSettings.MANUAL }
            click("Continue")
            await("Add profile")
        }

    /** FDS §3.7: what the owner of the computer has set is not asked. */
    @Test
    fun theSettingsFileAnswersItsSteps() {
        fixed[UploadSettings.consent] = false
        fixed[ReceiverSettings.source] = ReceiverSettings.MANUAL
        onScreen(size = DpSize(1000.dp, 760.dp)) {
            click("Get started")
            await("Where does your node send its data?")
            await("Step 3 of 4")
            click("Skip for now")
            await("Add profile")
        }
    }
}
