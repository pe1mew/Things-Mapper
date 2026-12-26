// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Stops the [work] while nobody can see the map, as with the screen of a phone off, and starts it again afterwards:
 * a session goes on for hours that way, and each fix would be drawn (REQ-NF-007).
 */
@Composable
internal fun WhileShown(
    key: Any,
    otherKey: Any = Unit,
    work: suspend CoroutineScope.() -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, key, otherKey) {
        val isShown = lifecycle.currentStateFlow.map { it.isAtLeast(Lifecycle.State.STARTED) }
        isShown.distinctUntilChanged().collectLatest { if (it) coroutineScope(work) }
    }
}
