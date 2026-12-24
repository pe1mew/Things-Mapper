// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * The model of one screen (TDS-8): its whole [state] in one value that never changes in place, and [on] for what the
 * user does. It outlives the turning of a phone, not the screen.
 */
internal abstract class ScreenModel<S : Any, E : Any> : ViewModel() {
    abstract val state: StateFlow<S>

    abstract fun on(event: E)

    /** Runs while the screen shows and shortly after it, so that turning the phone does not start it again. */
    protected fun Flow<S>.asState(first: S): StateFlow<S> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(PATIENCE_MS), first)

    private companion object {
        const val PATIENCE_MS = 5000L
    }
}
