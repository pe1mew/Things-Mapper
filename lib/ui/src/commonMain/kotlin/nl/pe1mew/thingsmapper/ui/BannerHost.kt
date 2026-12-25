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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.banner_count
import nl.pe1mew.thingsmapper.ui.resources.close
import nl.pe1mew.thingsmapper.ui.resources.show_all_banners
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds

/** The place of the banners: one at a time, and after a tap on their number all of them (04 GUI design, SCR-13). */
@Composable
internal fun BannerHost(
    queue: BannerQueue,
    on: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val banners = queue.shown
    var isOpen by rememberSaveable { mutableStateOf(false) }
    // The next time there are several, one shows again
    LaunchedEffect(banners.size) { if (banners.size < 2) isOpen = false }
    if (banners.isEmpty()) return
    if (isOpen && banners.size > 1) {
        Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            banners.forEach { BannerCard(it, on) }
        }
    } else {
        BannerCard(banners.first(), on, modifier, banners.size) { isOpen = true }
    }
}

@Composable
private fun BannerCard(
    banner: Banner,
    on: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
    count: Int = 1,
    onOpen: () -> Unit = {},
) {
    val colours = LocalColours.current
    val target = LocalMeasures.current.target
    // A screen reader tells it once, and not every minute how long it lasts
    var isNew by remember(banner.key) { mutableStateOf(true) }
    LaunchedEffect(banner.key) {
        delay(TELLING)
        isNew = false
    }
    val hasCross = banner.key.kind.hides != Hides.NEVER
    // Without a cross there is room for a word beside the title
    val isOneLine = !hasCross && banner.text == null && count == 1
    val hasWords = banner.buttons.isNotEmpty() || count > 1
    Column(
        modifier
            .fillMaxWidth()
            .background(colours.card, shape)
            .border(LINE, colours.of(banner.key.kind.tone), shape)
            .padding(bottom = if (hasWords && !isOneLine) 4.dp else 0.dp),
    ) {
        Row {
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = MARGIN, top = 14.dp, bottom = if (hasWords) 0.dp else 14.dp)
                    .then(if (isNew) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier),
                Arrangement.spacedBy(4.dp),
            ) {
                Text(banner.title.text(), style = MaterialTheme.typography.titleSmall)
                banner.text?.let { Text(it.text(), style = MaterialTheme.typography.bodyMedium) }
            }
            if (isOneLine) Row(Modifier.padding(end = MARGIN - AROUND_WORD)) { Buttons(banner, on) }
            if (hasCross) {
                IconButton({ on(HomeEvent.Close(banner.key)) }, Modifier.size(target)) {
                    Icon(Symbol.CLOSE.vector, stringResource(Res.string.close), tint = colours.onSurfaceVariant)
                }
            }
        }
        if (isOneLine || !hasWords) return@Column
        FlowRow(Modifier.fillMaxWidth().padding(horizontal = MARGIN - AROUND_WORD), Arrangement.spacedBy(8.dp)) {
            Buttons(banner, on)
            if (count > 1) {
                val all = stringResource(Res.string.show_all_banners)
                val number = phrase(Res.string.banner_count, phrase(1), phrase(count)).text()
                LinkButton(number, onOpen, Modifier.semantics { contentDescription = "$number. $all" })
            }
        }
    }
}

@Composable
private fun Buttons(
    banner: Banner,
    on: (HomeEvent) -> Unit,
) = banner.buttons.forEach { LinkButton(it.text.text(), { on(it.event) }) }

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

private val TELLING = 2.seconds
private val shape = RoundedCornerShape(12.dp)
private val LINE = 1.5.dp
private val MARGIN = 16.dp
private val AROUND_WORD = 8.dp
