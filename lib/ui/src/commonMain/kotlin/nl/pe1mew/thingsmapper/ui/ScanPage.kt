// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.camera_refused
import nl.pe1mew.thingsmapper.ui.resources.camera_why
import nl.pe1mew.thingsmapper.ui.resources.import_title
import nl.pe1mew.thingsmapper.ui.resources.open_file
import nl.pe1mew.thingsmapper.ui.resources.open_file_help
import nl.pe1mew.thingsmapper.ui.resources.open_file_instead
import nl.pe1mew.thingsmapper.ui.resources.phone_settings
import nl.pe1mew.thingsmapper.ui.resources.scan_code
import nl.pe1mew.thingsmapper.ui.resources.scan_code_help
import org.jetbrains.compose.resources.stringResource

/** *Scan a QR code* over the whole screen (04 GUI design, SCR-07): the system asks for the camera only here. */
@Composable
internal fun ScanPage(
    step: TransferStep.Scan,
    camera: CodeCamera,
    on: (TransferEvent) -> Unit,
) {
    val isAllowed by camera.isAllowed.whileShown()
    var hasAnswered by rememberSaveable { mutableStateOf(false) }
    val close = { on(TransferEvent.Close) }
    BackCloses(true, close)
    LaunchedEffect(camera) {
        if (!camera.isAllowed.value && !hasAnswered) camera.ask()
        hasAnswered = true
    }
    val cover = Modifier.fillMaxSize().background(LocalColours.current.surface).pointerInput(Unit) {}
    val isRefused = !isAllowed && hasAnswered
    Box(cover) {
        val foot: @Composable ColumnScope.() -> Unit = {
            step.problem?.let { Text(it.words().text(), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
            PageButtons {
                PageButton(stringResource(Res.string.open_file_instead), !isAllowed) { on(TransferEvent.Open) }
                if (isRefused) {
                    PageButton(
                        stringResource(Res.string.phone_settings),
                        isMain = false,
                        onClick = camera::openAppSettings,
                    )
                }
            }
        }
        val room = WindowInsets.safeDrawing.asPaddingValues()
        PageFrame(stringResource(Res.string.scan_code), room, close, foot) { place ->
            if (isAllowed) {
                Box(place, Alignment.Center) {
                    camera.Picture(Modifier.fillMaxSize().clipToBounds()) { on(TransferEvent.Read(it)) }
                    val line = LocalColours.current.primary
                    Box(
                        Modifier
                            .padding(FRAME)
                            .widthIn(max = WIDEST_FRAME)
                            .aspectRatio(1f)
                            .border(4.dp, line, corners),
                    )
                }
            } else {
                Column(place.padding(FRAME)) {
                    val why = if (isRefused) Res.string.camera_refused else Res.string.camera_why
                    Text(stringResource(why), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/** Where a profile comes from, on a device with a camera. */
@Composable
internal fun ImportChoice(on: (TransferEvent) -> Unit) =
    Sheet(stringResource(Res.string.import_title), { on(TransferEvent.Close) }) {
        val scan = stringResource(Res.string.scan_code_help)
        PageRow(stringResource(Res.string.scan_code), scan) { on(TransferEvent.Scan) }
        PageRow(stringResource(Res.string.open_file), stringResource(Res.string.open_file_help)) {
            on(TransferEvent.Open)
        }
    }

private val FRAME = 24.dp
private val WIDEST_FRAME = 320.dp
private val corners = RoundedCornerShape(16.dp)
