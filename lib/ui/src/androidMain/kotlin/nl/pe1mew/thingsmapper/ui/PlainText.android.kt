// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry

internal actual fun plainText(text: String): ClipEntry = ClipEntry(ClipData.newPlainText("", text))

internal actual suspend fun ClipEntry.words(): String? =
    clipData
        .takeIf { it.itemCount > 0 }
        ?.getItemAt(0)
        ?.text
        ?.toString()
