// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileFieldRule
import nl.pe1mew.thingsmapper.core.ProfileFieldSpec
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.field_network_name
import nl.pe1mew.thingsmapper.ui.resources.save
import org.jetbrains.compose.resources.getString
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** SCR-08 with the keyboard of the phone itself. */
@OptIn(ExperimentalTestApi::class)
class PhoneFormTest {
    private val fields =
        listOf(
            ProfileField.HOST,
            ProfileField.SECRET,
            ProfileField.APPLICATION_ID,
            ProfileField.DEVICE_IDS,
            ProfileField.TLS,
            ProfileField.NETWORK_NAME,
        )
    private val spec =
        ProfileFieldSpec(NetworkServerType.CHIRPSTACK_V4, fields.map { ProfileFieldRule(it, DetailLevel.BASIC, false) })
    private val profile = Profile(ProfileId("p"), "Lab", NetworkServerType.CHIRPSTACK_V4, "lab.example", 8883)

    @Test
    fun theFieldAndTheButtonsStayAboveTheKeyboard() =
        runAndroidComposeUiTest<ComponentActivity> {
            runOnUiThread { checkNotNull(activity).enableEdgeToEdge() }
            val form = ProfileForm(spec, profile)
            setContent {
                ThingsTheme(isDark = false) {
                    AppNavigation(false, null) { _, place ->
                        EditorPage(EditorParts(form, emptyList(), null, FormLook()) {}, place.room)
                    }
                }
            }
            runOnUiThread {
                // As in the manifest of the application: before Android 11 the window would shift up instead
                @Suppress("DEPRECATION")
                checkNotNull(activity).window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
            val (name, save) =
                runBlocking { getString(Res.string.field_network_name) to getString(Res.string.save) }
            // The lowest field, which the keyboard covers
            onNode(hasSetTextAction() and hasText(name)).performScrollTo().performClick()

            fun keyboard(): Int {
                val insets = ViewCompat.getRootWindowInsets(checkNotNull(activity).window.decorView)
                return checkNotNull(insets).getInsets(WindowInsetsCompat.Type.ime()).bottom
            }
            waitUntil(timeoutMillis = LONG) { keyboard() > 0 }
            // The keyboard and the form move for a moment
            var last = -1f
            waitUntil(timeoutMillis = LONG) {
                Thread.sleep(STEP)
                val now = onNode(hasText(save)).fetchSemanticsNode().boundsInWindow.bottom
                (now == last).also { last = now }
            }
            keepPicture("form-keyboard")
            val top = checkNotNull(activity).window.decorView.height - keyboard()
            val button = onNode(hasText(save)).fetchSemanticsNode().boundsInWindow
            val field = onNode(hasSetTextAction() and hasText(name)).fetchSemanticsNode().boundsInWindow
            val nearby = 32 * checkNotNull(activity).resources.displayMetrics.density
            assertTrue(button.bottom <= top && top - button.bottom < nearby, "$button above $top")
            assertTrue(field.bottom <= button.top && field.height > nearby, "$field above $button")
        }

    private fun keepPicture(name: String) {
        val folder = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: return
        val picture = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(folder, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private companion object {
        const val LONG = 20_000L
        const val STEP = 300L
    }
}
