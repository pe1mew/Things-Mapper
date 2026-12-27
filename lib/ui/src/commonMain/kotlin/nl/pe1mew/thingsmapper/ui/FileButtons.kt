// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.export_failed
import nl.pe1mew.thingsmapper.ui.resources.export_save
import nl.pe1mew.thingsmapper.ui.resources.share
import nl.pe1mew.thingsmapper.ui.resources.share_failed
import org.jetbrains.compose.resources.stringResource

/** Where a file of the app can go. */
internal enum class FileWay {
    SAVE,
    SHARE,
}

/** What the user can do with a file, and what went wrong with it. */
@Immutable
internal data class FileWays(
    val canShare: Boolean = false,
    val failed: FileWay? = null,
)

/** The sheet has done its work once the system offers the file. */
internal fun resultOf(isShared: Boolean): SaveResult = if (isShared) SaveResult.SAVED else SaveResult.FAILED

/** At the foot of a sheet about a file. */
@Composable
internal fun FileButtons(
    ways: FileWays,
    on: (FileWay) -> Unit,
) {
    when (ways.failed) {
        FileWay.SAVE -> {
            Note(stringResource(Res.string.export_failed), isWarning = true)
        }

        FileWay.SHARE -> {
            Note(stringResource(Res.string.share_failed), isWarning = true)
        }

        null -> {}
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (ways.canShare) PageButton(stringResource(Res.string.share), isMain = false) { on(FileWay.SHARE) }
        PageButton(stringResource(Res.string.export_save), isMain = true) { on(FileWay.SAVE) }
    }
}
