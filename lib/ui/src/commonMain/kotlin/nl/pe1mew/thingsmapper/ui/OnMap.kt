// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.core.with
import nl.pe1mew.thingsmapper.map.MapButton
import nl.pe1mew.thingsmapper.map.MapView
import nl.pe1mew.thingsmapper.map.Margins
import nl.pe1mew.thingsmapper.map.RecentreButton
import nl.pe1mew.thingsmapper.map.ZoomButtons
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.add_profile
import nl.pe1mew.thingsmapper.ui.resources.choose_node
import nl.pe1mew.thingsmapper.ui.resources.choose_source
import nl.pe1mew.thingsmapper.ui.resources.enter_key
import nl.pe1mew.thingsmapper.ui.resources.map_layers
import nl.pe1mew.thingsmapper.ui.resources.recentre
import nl.pe1mew.thingsmapper.ui.resources.zoom_in
import nl.pe1mew.thingsmapper.ui.resources.zoom_out
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What lies on the map keeps clear of the indicator bar and of the name of the source of the map. */
@Composable
internal fun Overlay(
    room: PaddingValues,
    top: Dp = LocalMeasures.current.bar,
    content: @Composable ColumnScope.() -> Unit,
) = Column(
    Modifier
        .padding(room)
        .padding(top = top, bottom = creditHeight())
        .padding(AROUND)
        .fillMaxSize(),
    content = content,
)

@Composable
internal fun TheMap(
    parts: MapParts,
    margins: Margins,
    modifier: Modifier,
) {
    val map = parts.state.map
    LaunchedEffect(map, margins) { map.margins = margins }
    // The kiosk has no browser
    val openPage: ((String) -> Unit)? = if (parts.place.layout == AppLayout.KIOSK) ({ }) else null
    MapView(map, parts.state.tiles, modifier, openPage)
}

/** A banner at the top, and in the middle what has to be done before a session can start. */
@Composable
internal fun Notices(
    parts: MapParts,
    modifier: Modifier,
) = Box(modifier.fillMaxWidth()) {
    Column(Modifier.widthIn(max = WIDEST_BANNER), Arrangement.spacedBy(8.dp)) {
        BannerHost(parts.home.banners, parts.on)
        parts.home.ended?.let {
            EndedCard(it, parts.state.figures, parts.on, Modifier.weight(1f, fill = false))
        }
        parts.home.profile
            ?.takeIf { parts.home.isReady }
            ?.let { ReadyCard(it) { parts.on(HomeEvent.Introduced(false)) } }
    }
    parts.home.missing?.let { missing ->
        val remedy = missing.remedy?.let { Remedy(it) { parts.onSolve(missing) } }
        NoticeCard(missing.phrase(), Modifier.align(Alignment.Center), remedy)
    }
}

internal class Remedy(
    val name: StringResource,
    val onClick: () -> Unit,
)

/** What a tap on the button of the card does; null while no screen can help. */
private val StartProblem.remedy: StringResource?
    get() =
        when (this) {
            StartProblem.NO_PROFILE -> Res.string.add_profile
            StartProblem.NO_NODE -> Res.string.choose_node
            StartProblem.NO_SECRET -> Res.string.enter_key
            StartProblem.NO_POSITION_SOURCE -> Res.string.choose_source
            StartProblem.NOT_IN_BUILD -> null
        }

@Composable
internal fun NoticeCard(
    phrase: Phrase,
    modifier: Modifier = Modifier,
    remedy: Remedy? = null,
) {
    val colours = LocalColours.current
    val shape = RoundedCornerShape(12.dp)
    val look = modifier.background(colours.card, shape).border(1.dp, colours.outline, shape).padding(AROUND)
    Column(look, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(phrase.text(), style = MaterialTheme.typography.titleSmall)
        remedy?.let {
            val place = Modifier.padding(top = 8.dp).heightIn(min = LocalMeasures.current.target)
            Button(it.onClick, place) { Text(stringResource(it.name), style = MaterialTheme.typography.labelLarge) }
        }
    }
}

/** From the top: re-centre, plus and minus, layers. */
@Composable
internal fun Controls(
    parts: MapParts,
    sheet: LayersToggle,
    hasZoom: Boolean = true,
) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val map = parts.state.map
    val size = LocalMeasures.current.target
    RecentreButton(map, stringResource(Res.string.recentre), size = size)
    if (hasZoom) ZoomButtons(map, stringResource(Res.string.zoom_in), stringResource(Res.string.zoom_out), size = size)
    val name = stringResource(Res.string.map_layers)
    MapButton(map, Symbol.LAYERS.vector, name, Modifier.size(size)) { sheet.open(!sheet.isOpen) }
}

@Composable
internal fun BoxScope.LayersCard(
    parts: MapParts,
    sheet: LayersToggle,
    modifier: Modifier,
) = LayersSheet(
    parts.state,
    parts.onMap,
    sheet.close,
    modifier.padding(AROUND).align(Alignment.BottomEnd).width(LAYERS_CARD),
    isCard = true,
)

/** What the card with the layers takes of the map, in pixels. */
@Composable
internal fun cardWidth(room: PaddingValues): Int {
    val end = room.calculateEndPadding(LocalLayoutDirection.current)
    return with(LocalDensity.current) { (LAYERS_CARD + AROUND * 2 + end).roundToPx() }
}

/** The strip with the name of the source of the map, which nothing may cover (REQ-F-061). */
@Composable
internal fun creditHeight(): Dp = with(LocalDensity.current) { CREDIT.toDp() }

private val CREDIT = 18.sp

/** A banner over a whole desktop could not be read at a glance. */
private val WIDEST_BANNER = 560.dp

/** Between the edge of the map and what lies on it. */
internal val AROUND = 12.dp

/** The width of the card with the layers. */
internal val LAYERS_CARD = 328.dp
