// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.cancel
import nl.pe1mew.thingsmapper.ui.resources.stop
import nl.pe1mew.thingsmapper.ui.resources.stop_question
import org.jetbrains.compose.resources.stringResource

/**
 * The keys of the desktop (04 GUI design, SCR-20) for the map in [content]: *Space* starts and stops, *F* follows, *L*
 * opens the layers, *+* and *−* zoom. *Space* is easily hit, so *Stop* asks first; its button does not.
 */
@Composable
internal fun MapKeys(
    parts: MapParts,
    onLayers: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    var isAsking by remember { mutableStateOf(false) }
    LaunchedEffect(isAsking) { if (!isAsking) focus.requestFocus() }
    val map = parts.state.map
    val actions =
        mapOf(
            Key.Spacebar to {
                when (parts.home.control) {
                    Control.START -> {
                        parts.on(HomeEvent.Start)
                    }

                    Control.STOP -> {
                        isAsking = true
                    }

                    Control.BUSY -> {}
                }
            },
            Key.F to map.following::resume,
            Key.L to onLayers,
        ) + zoomIn.associateWith { { map.zoom(scope, 1) } } + zoomOut.associateWith { { map.zoom(scope, -1) } }
    val keys = Modifier.onPreviewKeyEvent { it.isPlain && it.runs(actions) }
    Box(keys.focusRequester(focus).focusable()) { content() }
    if (isAsking) StopQuestion({ parts.on(HomeEvent.Stop) }) { isAsking = false }
}

private val KeyEvent.isPlain get() = !isCtrlPressed && !isAltPressed && !isMetaPressed

/** Takes the release of the key as well, or it would press the button that has the focus. */
private fun KeyEvent.runs(actions: Map<Key, () -> Unit>): Boolean {
    val action = actions[key] ?: return false
    if (type == KeyEventType.KeyDown) action()
    return true
}

@Composable
private fun StopQuestion(
    onStop: () -> Unit,
    onClose: () -> Unit,
) = AlertDialog(
    onDismissRequest = onClose,
    title = { Text(stringResource(Res.string.stop_question)) },
    confirmButton = {
        TextButton({
            onClose()
            onStop()
        }) { Text(stringResource(Res.string.stop)) }
    },
    dismissButton = { TextButton(onClose) { Text(stringResource(Res.string.cancel)) } },
)

/** *Back* of the phone, and *Escape* on the desktop. */
@Composable
internal fun BackCloses(
    isOpen: Boolean,
    onClose: () -> Unit,
) = NavigationBackHandler(
    rememberNavigationEventState(NavigationEventInfo.None),
    isBackEnabled = isOpen,
    onBackCompleted = onClose,
)

private val zoomIn = listOf(Key.Plus, Key.Equals, Key.NumPadAdd)
private val zoomOut = listOf(Key.Minus, Key.NumPadSubtract)
