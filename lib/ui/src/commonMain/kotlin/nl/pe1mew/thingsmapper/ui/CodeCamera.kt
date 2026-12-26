// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.StateFlow

/** The camera of the device, to read a QR code with (FDS-1.5). Nothing that it sees is kept. */
public interface CodeCamera {
    /** Whether the user lets the app use it. */
    public val isAllowed: StateFlow<Boolean>

    /** Asks the user in a window of the system, and returns after the answer. */
    public suspend fun ask()

    /** The page of this app in the settings of the phone. */
    public fun openAppSettings()

    /** What the camera sees, for as long as it is on the screen; [onCode] gets the text of every code in it. */
    @Composable
    public fun Picture(
        modifier: Modifier,
        onCode: (String) -> Unit,
    )
}
