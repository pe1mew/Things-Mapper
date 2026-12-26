// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * What a model has to show, asked for only while somebody can see it (REQ-NF-007): a model that nobody asks lets go of
 * the position. Stays on the thread of the screen, unlike `collectAsStateWithLifecycle`, which needs a main thread.
 */
@Composable
internal fun <T> StateFlow<T>.whileShown(): State<T> {
    val source = this
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(source.value, source, lifecycle) {
        val isShown = lifecycle.currentStateFlow.map { it.isAtLeast(Lifecycle.State.STARTED) }
        isShown.distinctUntilChanged().collectLatest { shown -> if (shown) source.collect { value = it } }
    }
}

/** Runs the [work] while somebody can see it, and anew when one of the keys changes. */
@Composable
internal fun WhileShown(
    key: Any?,
    other: Any?,
    work: suspend () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(key, other, lifecycle) {
        val isShown = lifecycle.currentStateFlow.map { it.isAtLeast(Lifecycle.State.STARTED) }
        isShown.distinctUntilChanged().collectLatest { shown -> if (shown) work() }
    }
}
