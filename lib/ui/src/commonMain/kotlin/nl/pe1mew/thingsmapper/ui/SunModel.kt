// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.sunThemeOf

/** Whether the drive view is dark whatever the theme: from sunset to sunrise (FDS-12.3). */
internal class SunModel(
    app: Mapper,
) : ViewModel() {
    val isNight: StateFlow<Boolean> =
        sunThemeOf(app).isDark.stateIn(viewModelScope, SharingStarted.WhileSubscribed(PATIENCE_MS), false)

    private companion object {
        const val PATIENCE_MS = 5000L
    }
}
