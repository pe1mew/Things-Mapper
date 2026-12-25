// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileReading
import nl.pe1mew.thingsmapper.testing.ScriptedCertificates
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** FDS-1.5 on the screen: TC-PR-07, TC-PR-16 and TC-PR-23. */
@OptIn(ExperimentalTestApi::class)
class ProfileTransferTest : MapperOnScreen() {
    private val desk = DpSize(1000.dp, 900.dp)
    private val full = van.copy(name = "Van – 1", host = "eu1.example", applicationId = "my-app", tenantId = "ttn")

    private fun stored(): List<Profile> = runBlocking { stores.profiles.profiles().first() }

    private fun secretOf(profile: Profile) = runBlocking { profile.secretRef?.let { secrets.get(it) }?.reveal() }

    private fun found(text: String) = assertIs<ProfileReading.Found>(app.profiles.read(text), text)

    private fun ComposeUiTest.click(text: String) = onNodeWithText(text).performClick()

    private fun ComposeUiTest.awaitGone(text: String) = waitUntil(timeoutMillis = LONG) { !has(text) }

    private fun ComposeUiTest.includeKey() = onNode(isToggleable() and hasText("Include key"))

    private fun onProfiles(test: ComposeUiTest.() -> Unit) =
        onScreen(size = desk) {
            onNodeWithText("Profiles").performClick()
            await("Add profile")
            test()
        }

    private fun ComposeUiTest.choose(action: String) {
        awaitNamed("More actions for Van – 1")
        press("More actions for Van – 1")
        click(action)
    }

    private fun open(
        text: String?,
        name: String = "van.json",
    ) {
        chosen = ChosenFile(name, text)
    }

    /** With [more] members. */
    private fun file(more: String = "") =
        """{"thingsmapper_profile":1,"type":"tts_v3","name":"Car","host":"h","application_id":"my-app"$more}"""

    @Test
    fun anExportHasTheKeyOnlyAfterTheWarning() {
        prepare(full)
        onProfiles {
            choose("Export")
            await("Export Van – 1")
            includeKey().assertIsOff()
            click("Save as a file")
            awaitGone("Save as a file")
            choose("Export")
            includeKey().performClick()
            await("Include the key?")
            click("Cancel")
            includeKey().assertIsOff().performClick()
            await("Include the key?")
            click("Include")
            includeKey().assertIsOn()
            click("Save as a file")
            awaitGone("Save as a file")
            // Off again for the next one
            choose("Export")
            includeKey().assertIsOff().performClick()
            click("Include")
            includeKey().performClick()
            includeKey().assertIsOff()
            click("Save as a file")
            awaitGone("Save as a file")
        }
        assertEquals(List(3) { "thingsmapper-van-1.json" }, written.map { it.first })
        assertEquals(listOf(null, "a-long-key", null), written.map { found(it.second).secret?.reveal() })
        assertEquals(listOf(false, true, false), written.map { it.third })
        assertEquals(full.copy(secretRef = null), found(written[0].second).profile.copy(id = full.id))
    }

    @Test
    fun aFileThatCannotBeWrittenIsTold() {
        prepare(full)
        onProfiles {
            choose("Export")
            result = SaveResult.CANCELLED
            click("Save as a file")
            waitForIdle()
            assertTrue(has("Save as a file") && !has("could not be written"))
            result = SaveResult.FAILED
            click("Save as a file")
            await("The file could not be written")
        }
        assertTrue(written.isEmpty())
    }

    /** Read from the screen as the camera of a phone would. */
    private fun ComposeUiTest.scan(): String {
        awaitNamed("QR code of Van – 1")
        val image = onNodeWithContentDescription("QR code of Van – 1").captureToImage()
        val bitmap = image.asSkiaBitmap()
        val pixels = IntArray(image.width * image.height) { bitmap.getColor(it % image.width, it / image.width) }
        val light = RGBLuminanceSource(image.width, image.height, pixels)
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(light))).text
    }

    @Test
    fun theCodeHoldsTheProfile() {
        prepare(full)
        onProfiles {
            choose("Show QR code")
            val (profile, noKey) = found(scan())
            assertEquals(full.copy(id = profile.id, secretRef = null) to null, profile to noKey)
            includeKey().performClick()
            click("Include")
            waitUntil(timeoutMillis = LONG) { isNamed("QR code of Van – 1") }
            assertEquals("a-long-key", found(scan()).secret?.reveal())
            includeKey().performClick()
            waitUntil(timeoutMillis = LONG) { isNamed("QR code of Van – 1") }
            assertEquals(null, found(scan()).secret)
            press("Close")
            choose("Show QR code")
            includeKey().assertIsOff()
        }
    }

    /** It has no dialogs to choose a file in. */
    @Test
    fun theKioskHasTheCodeOnly() {
        prepare(full.copy(deviceIds = emptyList()))
        onScreen(isKiosk = true) {
            await("Choose a node")
            click("Choose a node")
            await("Find the server")
            press("Back")
            await("Add profile")
            assertFalse(has("Import"))
            press("More actions for Van – 1")
            await("Show QR code")
            assertFalse(has("Export"))
        }
    }

    @Test
    fun aProfileThatDoesNotFitInACodeSaysSo() {
        prepare(full.copy(caCertificate = ScriptedCertificates.pem("A".repeat(4000)), secretRef = null))
        onProfiles {
            choose("Show QR code")
            await("too large for a QR code")
            // There is none to include
            assertFalse(has("Include key"))
        }
    }

    @Test
    fun anImportShowsWhatItIsBeforeItIsSaved() {
        val authority = ScriptedCertificates.pem("Lab").replace("\n", "\\n")
        open(file(""","secret":"the-key","device_ids":["one"],"ca_certificate":"$authority""""))
        onProfiles {
            click("Import")
            await("Save this profile?")
            for (text in listOf(
                "Car",
                "The Things Stack v3",
                "h:8883",
                "encrypted",
                "my-app",
                "one",
                "Lab",
                "van.json",
            )) {
                assertTrue(has(text), text)
            }
            await("The app stores the key apart from the profile")
            assertFalse(has("the-key") || has("Send to my server"))
            click("Cancel")
            awaitGone("Save this profile?")
            assertTrue(stored().isEmpty())
            click("Import")
            await("Save this profile?")
            click("Save")
            await("1 node")
            assertFalse(has("The key of this profile is missing"))
        }
        assertEquals("Car" to "the-key", stored().single().run { name to secretOf(this) })
    }

    @Test
    fun withoutItsKeyTheFormAsksForIt() {
        open(file())
        onProfiles {
            click("Import")
            await("After saving, the app asks for the key.")
            click("Save")
            await("Still to fill in: API key")
        }
        assertEquals(null, stored().single().secretRef)
    }

    @Test
    fun aServerThatNeedsNoPasswordIsNotAskedForOne() {
        val id = "11111111-2222-3333-4444-555555555555"
        open("""{"thingsmapper_profile":1,"type":"chirpstack_v4","host":"h","application_id":"$id"}""")
        onProfiles {
            click("Import")
            await("Fill in the password afterwards")
            click("Save")
            await("no node yet")
            assertFalse(has("Edit profile"))
        }
        assertFalse(stored().single().contribute)
    }

    @Test
    fun withoutEncryptionTheUserHasToAcceptIt() {
        open(file(""","tls":false,"secret":"k""""))
        onProfiles {
            click("Import")
            await("not encrypted")
            click("Save")
            await("Connect without encryption?")
            onNodeWithText("Do not encrypt").assertExists()
            // The question lies above the sheet, which has a button of the same name
            onAllNodesWithText("Cancel").onLast().performClick()
            awaitGone("Connect without encryption?")
            assertTrue(stored().isEmpty())
            click("Save")
            click("Do not encrypt")
            awaitGone("Save this profile?")
            waitUntil(timeoutMillis = LONG) { stored().isNotEmpty() }
        }
        assertTrue(stored().single().run { !tls && insecureAcknowledged })
    }

    @Test
    fun whatCannotBeUsedSaysWhy() {
        val reasons =
            listOf(
                null to "This is not a Things Mapper profile",
                "hello" to "This is not a Things Mapper profile",
                """{"thingsmapper_profile":2}""" to "a newer version of Things Mapper",
                """{"thingsmapper_profile":1,"type":"tts_v3_proxy"}""" to "of the kind tts_v3_proxy",
                file(""","port":0,"tenant_id":"A"""") to "Missing or wrong: tenant_id, port",
            )
        onProfiles {
            open(reasons.first().first, "holiday.jpg")
            click("Import")
            await("holiday.jpg")
            for ((text, reason) in reasons) {
                open(text)
                click("Open another file")
                await(reason)
                await("van.json")
            }
            open(file())
            click("Open another file")
            await("Save this profile?")
            press("Close")
            // The user has chosen no file after all
            chosen = null
            click("Import")
            waitForIdle()
            assertFalse(has("Save this profile?"))
        }
        assertTrue(stored().isEmpty())
    }

    @Test
    fun aCertificateAuthorityComesFromAFile() {
        prepare(full.copy(type = NetworkServerType.TTS_V3))
        val pem = ScriptedCertificates.pem("Lab authority")
        onProfiles {
            choose("Edit")
            onNodeWithText("More options").performScrollTo().performClick()
            open("no certificate")
            onNodeWithText("Choose a file").performScrollTo().performClick()
            await("That file holds no certificate")
            open("-----BEGIN PRIVATE KEY-----\nAAAA\n-----END PRIVATE KEY-----\n$pem\n", "ca.pem")
            onNodeWithText("Choose a file").performClick()
            await("Lab authority")
            assertFalse(has("That file holds no certificate"))
            click("Save")
            await("Add profile")
        }
        assertEquals(pem, stored().single().caCertificate)
    }

    @Test
    fun theNameOfAFileSuitsEveryComputer() {
        val names =
            mapOf(
                "Van – 1" to "thingsmapper-van-1.json",
                "../../etc/x:y" to "thingsmapper-etc-x-y.json",
                "–" to "thingsmapper.json",
                "Zürich" to "thingsmapper-zürich.json",
            )
        for ((name, file) in names) assertEquals(file, fileName(name))
        assertEquals(65, fileName("x".repeat(100)).length)
    }
}
