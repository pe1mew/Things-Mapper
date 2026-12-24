// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.secret_show
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

/** REQ-F-171: what the keyboard of the phone hears about a field with a secret. */
@OptIn(ExperimentalTestApi::class)
class PhoneKeyboardTest {
    @Test
    fun theKeyboardKnowsThatItIsAPassword() =
        runAndroidComposeUiTest<ComponentActivity> {
            setContent { ThingsTheme(isDark = false) { SecretField(TextFieldState(), "API key") } }
            onNodeWithText("API key").performClick()
            assertEquals(expected, inputType())
            // Also while the secret can be read
            onNodeWithContentDescription(getString(Res.string.secret_show)).performClick()
            assertEquals(expected, inputType())
        }

    private val expected = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD

    /** The kind of text, without suggestions, corrections or capitals. */
    private fun AndroidComposeUiTest<ComponentActivity>.inputType(): Int {
        waitForIdle()
        val info = EditorInfo()
        runOnUiThread { checkNotNull(checkNotNull(activity).currentFocus).onCreateInputConnection(info) }
        return info.inputType
    }
}
