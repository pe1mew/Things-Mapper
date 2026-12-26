// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.Profile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** *Scan a QR code*: TC-PR-16 and TC-PR-23. */
@OptIn(ExperimentalTestApi::class)
class ScanTest : MapperOnScreen() {
    private val size = DpSize(360.dp, 740.dp)

    /** Its user agrees when [agrees]; the test holds the code before it. */
    private inner class Lens(
        private val agrees: Boolean = true,
    ) : CodeCamera {
        override val isAllowed = MutableStateFlow(false)
        val asked = mutableListOf<String>()
        var see: (String) -> Unit = {}

        override suspend fun ask() {
            asked += "camera"
            isAllowed.value = agrees
        }

        override fun openAppSettings() {
            asked += "settings"
        }

        @Composable
        override fun Picture(
            modifier: Modifier,
            onCode: (String) -> Unit,
        ) {
            see = onCode
            Box(modifier.semantics { contentDescription = "camera" })
        }
    }

    private fun code(more: String = "") =
        """{"thingsmapper_profile":1,"type":"tts_v3","name":"Car","host":"h","application_id":"my-app"$more}"""

    private fun stored(): List<Profile> = runBlocking { stores.profiles.profiles().first() }

    private fun scanning(
        lens: Lens,
        test: ComposeUiTest.() -> Unit,
    ) {
        camera = lens
        platform = "android"
        onScreen(size = size) {
            click("More")
            click("Profiles")
            click("Import")
            assertEquals(emptyList(), lens.asked)
            click("Scan a QR code")
            test()
        }
    }

    @Test
    fun aCodeBecomesAProfile() {
        val lens = Lens()
        scanning(lens) {
            awaitNamed("camera")
            lens.see("https://example.org")
            await("This is not a Things Mapper profile")
            // It goes on
            assertTrue(isNamed("camera"))
            lens.see(code(""","secret":"a-key","device_ids":["node-1"]"""))
            await("Save this profile?")
            await("QR code")
            // What the camera still sees changes nothing any more
            lens.see(code().replace("Car", "Other"))
            click("Save")
            awaitGone("Save this profile?")
            await("Car")
        }
        assertEquals("Car", stored().single().name)
        assertEquals(listOf("camera"), lens.asked)
    }

    /** TC-PR-23. */
    @Test
    fun withoutTheCameraThereIsAFile() {
        val lens = Lens(agrees = false)
        chosen = ChosenFile("van.json", code())
        scanning(lens) {
            await("Scanning a code needs the camera")
            click("Open the phone’s settings")
            assertEquals(listOf("camera", "settings"), lens.asked)
            // Back from there, with another answer
            lens.isAllowed.value = true
            awaitNamed("camera")
            lens.isAllowed.value = false
            await("Scanning a code needs the camera")
            click("Open a file instead")
            await("Save this profile?")
            await("van.json")
        }
    }

    /** FDS-12.1: the first start ends with it, and asks for what it lacks. */
    @Test
    fun theFirstStartTakesACode() {
        val lens = Lens()
        isFirstStart = true
        camera = lens
        onScreen(size = size) {
            click("Get started")
            click("Continue")
            click("I have a profile")
            click("Scan a QR code")
            awaitNamed("camera")
            lens.see(code(""","device_ids":["node-1"]"""))
            click("Save")
            await("Get an API key")
            assertFalse(has("Continue"))
        }
    }
}
