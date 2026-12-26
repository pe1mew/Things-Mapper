// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.paste
import nl.pe1mew.thingsmapper.ui.resources.secret_hide
import nl.pe1mew.thingsmapper.ui.resources.secret_show
import org.jetbrains.compose.resources.stringResource

/**
 * The only field for a key, a password or a code (REQ-F-170, F-171): hidden until the user taps the eye, and hidden
 * again after leaving the screen or turning the phone. The keyboard neither changes nor learns the text, and nobody
 * can copy it out of the field.
 *
 * The [ScreenModel] keeps the [state]. Never `rememberTextFieldState`: Android would write the secret to a file.
 */
@Composable
internal fun SecretField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    /** What is wrong with it, or how to get one. */
    help: String? = null,
    isWrong: Boolean = false,
    /** For a secret that nobody types; the button makes room for the eye as soon as there is one. */
    onPaste: (() -> Unit)? = null,
) {
    // Not saved, so that it comes back hidden
    var isShown by remember { mutableStateOf(false) }
    OutlinedSecureTextField(
        state,
        modifier,
        label = { Text(label) },
        trailingIcon = {
            if (onPaste != null && state.text.isEmpty()) {
                Button(onPaste, Modifier.padding(end = 8.dp)) { Text(stringResource(Res.string.paste)) }
                return@OutlinedSecureTextField
            }
            val eye = if (isShown) Symbol.HIDDEN else Symbol.SHOWN
            IconButton({ isShown = !isShown }, Modifier.size(LocalMeasures.current.target)) {
                Icon(eye.vector, stringResource(if (isShown) Res.string.secret_hide else Res.string.secret_show))
            }
        },
        supportingText = help?.let { { Text(it) } },
        isError = isWrong,
        textObfuscationMode = if (isShown) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        keyboardOptions = secretKeyboard,
    )
}

/** Keyboards show no suggestions for a password and do not learn it. */
internal val secretKeyboard =
    KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        keyboardType = KeyboardType.Password,
    )
