// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.banner_count
import nl.pe1mew.thingsmapper.ui.resources.close
import nl.pe1mew.thingsmapper.ui.resources.show_all_banners
import org.jetbrains.compose.resources.stringResource

/** The place of the banners: one at a time, and after a tap on their number all of them (04 GUI design, SCR-13). */
@Composable
internal fun BannerHost(
    queue: BannerQueue,
    onClose: (BannerKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    val banners = queue.shown
    var isOpen by rememberSaveable { mutableStateOf(false) }
    // The next time there are several, one shows again
    LaunchedEffect(banners.size) { if (banners.size < 2) isOpen = false }
    if (banners.isEmpty()) return
    if (isOpen && banners.size > 1) {
        Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            banners.forEach { BannerCard(it, { onClose(it.key) }) }
        }
    } else {
        BannerCard(banners.first(), { onClose(banners.first().key) }, modifier, banners.size) { isOpen = true }
    }
}

@Composable
private fun BannerCard(
    banner: Banner,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int = 1,
    onOpen: () -> Unit = {},
) {
    val colours = LocalColours.current
    val target = LocalMeasures.current.target
    val hasCross = banner.key.kind.hides != Hides.NEVER
    // Without a cross there is room for a word beside the title
    val isOneLine = !hasCross && banner.text == null && count == 1
    Column(
        modifier
            .fillMaxWidth()
            .background(colours.card, shape)
            .border(LINE, colours.of(banner.key.kind.tone), shape)
            .padding(bottom = if (isOneLine) 0.dp else 4.dp),
    ) {
        Row {
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = MARGIN, top = 14.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                Arrangement.spacedBy(4.dp),
            ) {
                Text(banner.title.text(), style = MaterialTheme.typography.titleSmall)
                banner.text?.let { Text(it.text(), style = MaterialTheme.typography.bodyMedium) }
            }
            if (isOneLine) Row(Modifier.padding(end = MARGIN - AROUND_WORD)) { Buttons(banner) }
            if (hasCross) {
                IconButton(onClose, Modifier.size(target)) {
                    Icon(Symbol.CLOSE.vector, stringResource(Res.string.close), tint = colours.onSurfaceVariant)
                }
            }
        }
        if (isOneLine) return@Column
        FlowRow(Modifier.fillMaxWidth().padding(horizontal = MARGIN - AROUND_WORD), Arrangement.spacedBy(8.dp)) {
            Buttons(banner)
            if (count > 1) {
                val all = stringResource(Res.string.show_all_banners)
                val number = phrase(Res.string.banner_count, phrase(1), phrase(count)).text()
                LinkButton(number, onOpen, Modifier.semantics { contentDescription = "$number. $all" })
            }
        }
    }
}

@Composable
private fun Buttons(banner: Banner) = banner.buttons.forEach { LinkButton(it.text.text(), it.onClick) }

/** A word that can be tapped, in a place that a finger finds. */
@Composable
private fun LinkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val target = LocalMeasures.current.target
    val least = Modifier.sizeIn(minWidth = target, minHeight = target)
    TextButton(onClick, modifier.then(least), contentPadding = PaddingValues(horizontal = AROUND_WORD)) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

private val shape = RoundedCornerShape(12.dp)
private val LINE = 1.5.dp
private val MARGIN = 16.dp
private val AROUND_WORD = 8.dp
