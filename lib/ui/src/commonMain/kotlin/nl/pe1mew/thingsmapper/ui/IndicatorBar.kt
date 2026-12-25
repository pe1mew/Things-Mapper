// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.indicators_fold_in
import nl.pe1mew.thingsmapper.ui.resources.indicators_fold_out
import org.jetbrains.compose.resources.stringResource
import kotlin.math.ceil

/** A dot in the colour of a state; the words beside it say the same. */
@Composable
internal fun ToneDot(
    tone: Tone,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(LocalMeasures.current.dot).background(LocalColours.current.of(tone), CircleShape))
}

/**
 * The live indicators in one low strip along the upper edge of the map (04 GUI design, section 2.4). It says as much
 * as fits; a tap folds out a row for each of them, and a tap on a row opens its detail. [room] is what the system
 * covers there: the strip also colours that part, so that the clock of the phone can be read.
 */
@Composable
internal fun IndicatorBar(
    indicators: List<Indicator>,
    onOpen: (IndicatorKind) -> Unit,
    modifier: Modifier = Modifier,
    room: PaddingValues = PaddingValues(0.dp),
    isOpenAtFirst: Boolean = false,
) {
    val colours = LocalColours.current
    val measures = LocalMeasures.current
    var isOpen by rememberSaveable { mutableStateOf(isOpenAtFirst) }
    val direction = LocalLayoutDirection.current
    val sides = PaddingValues(room.calculateStartPadding(direction), 0.dp, room.calculateEndPadding(direction), 0.dp)
    val words = indicators.map { it.spoken() }.joinToString("; ")
    val action = stringResource(if (isOpen) Res.string.indicators_fold_in else Res.string.indicators_fold_out)
    Box(modifier.fillMaxWidth()) {
        Column(Modifier.background(colours.card).clearAndSetSemantics {}) {
            Spacer(Modifier.height(room.calculateTopPadding()))
            Strip(indicators, isOpen, Modifier.padding(sides).height(measures.bar))
            HorizontalDivider(color = colours.outline)
        }
        // What can be touched reaches below the strip, which is lower than a finger needs, and not under the system
        val touches = remember { MutableInteractionSource() }
        Box(
            Modifier
                .padding(sides)
                .padding(top = room.calculateTopPadding())
                .fillMaxWidth()
                .height(measures.target)
                .clickable(touches, null, onClickLabel = action, role = Role.Button) { isOpen = !isOpen }
                .semantics { contentDescription = words },
        )
        if (isOpen) {
            Column(Modifier.padding(top = room.calculateTopPadding() + measures.bar).background(colours.card)) {
                HorizontalDivider(color = colours.outline)
                Rows(indicators, onOpen, Modifier.padding(sides))
                HorizontalDivider(color = colours.outline)
            }
        }
    }
}

@Composable
private fun Strip(
    indicators: List<Indicator>,
    isOpen: Boolean,
    modifier: Modifier,
) {
    val measures = LocalMeasures.current
    val style = MaterialTheme.typography.bodyMedium
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    @Composable
    fun Phrase.width(): Dp {
        val pixels = measurer.measure(text(), style, maxLines = 1).size.width
        return with(density) { pixels.toDp() }
    }
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = AT_ENDS)) {
        val around = measures.icon + AFTER_ICON
        val needs =
            indicators.map {
                val brief = it.brief.width()
                Need(it.kind, it.tone, it.full.width(), if (it.isBriefName) brief.coerceAtMost(LEAST_NAME) else brief)
            }
        val free = maxWidth - measures.icon - (around + BETWEEN) * needs.size
        val shown = shown(needs, free)
        Row(Modifier.fillMaxWidth().height(measures.bar), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                indicators.forEachIndexed { index, indicator ->
                    val words =
                        when (shown[index]) {
                            Shown.FULL -> indicator.full.text()
                            Shown.BRIEF -> indicator.brief.text()
                            Shown.MARK -> MARK
                            Shown.ICON -> null
                        }
                    // Only a name can be too long, and gives way to what the others say
                    val place =
                        if (indicator.kind ==
                            IndicatorKind.LINK
                        ) {
                            Modifier.weight(1f, fill = false)
                        } else {
                            Modifier
                        }
                    Row(place.padding(end = BETWEEN), verticalAlignment = Alignment.CenterVertically) {
                        IconWithDot(indicator)
                        Spacer(Modifier.width(AFTER_ICON))
                        words?.let {
                            val bold = FontWeight.Bold.takeIf { _ -> shown[index] == Shown.MARK }
                            Text(it, fontWeight = bold, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            val arrow = if (isOpen) Symbol.FOLD_IN else Symbol.FOLD_OUT
            Icon(arrow.vector, null, Modifier.size(measures.icon), LocalColours.current.onSurfaceVariant)
        }
    }
}

@Composable
private fun IconWithDot(indicator: Indicator) {
    val colours = LocalColours.current
    val icon = LocalMeasures.current.icon
    val dot = LocalMeasures.current.dot
    Box(Modifier.size(icon)) {
        Icon(indicator.kind.icon.vector, null, Modifier.size(icon), colours.onSurfaceVariant)
        // With an edge, so that the lines of the icon do not touch it
        val place = Modifier.align(Alignment.BottomEnd).offset(x = dot / 3, y = dot / 6)
        Box(place.size(dot + 3.dp).background(colours.card, CircleShape), Alignment.Center) { ToneDot(indicator.tone) }
    }
}

/** One below the other, or in pairs where there is room. */
@Composable
private fun Rows(
    indicators: List<Indicator>,
    onOpen: (IndicatorKind) -> Unit,
    modifier: Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= PAIRS) 2 else 1
        // A large font on a phone that lies on its side needs more than its height
        Column(Modifier.verticalScroll(rememberScrollState())) {
            for (row in indicators.chunked(columns)) {
                Row { for (indicator in row) IndicatorRow(indicator, { onOpen(indicator.kind) }, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun IndicatorRow(
    indicator: Indicator,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colours = LocalColours.current
    val words = indicator.spoken()
    Row(
        modifier
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = LocalMeasures.current.target)
            .semantics { contentDescription = words }
            .padding(horizontal = AT_ENDS, vertical = 4.dp)
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(indicator.kind.icon.vector, null, Modifier.size(LocalMeasures.current.icon), colours.onSurfaceVariant)
        Column(Modifier.weight(1f).padding(horizontal = AT_ENDS)) {
            val label = stringResource(indicator.kind.label)
            Text(label, color = colours.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            Row {
                val style = MaterialTheme.typography.bodyMedium
                if (indicator.name != null) {
                    val cut = TextOverflow.Ellipsis
                    Text(indicator.name, Modifier.weight(1f, fill = false), style = style, maxLines = 1, overflow = cut)
                }
                val state = indicator.state.text()
                Text(if (indicator.name == null) state else SEPARATOR + state, style = style)
            }
        }
        ToneDot(indicator.tone)
    }
}

/** For a screen reader. */
@Composable
internal fun Indicator.spoken() = listOfNotNull(stringResource(kind.label), name, state.text()).joinToString()

/** What the strip says of one indicator. */
internal enum class Shown {
    FULL,
    BRIEF,

    /** Something is wrong, and there is no room to say what; the colour alone may not be seen (REQ-NF-030). */
    MARK,

    /** Nothing is wrong. */
    ICON,
}

/** The widths of the texts of an indicator. */
internal data class Need(
    val kind: IndicatorKind,
    val tone: Tone,
    val full: Dp,
    val brief: Dp,
)

/**
 * What fits in [room], the width for the texts alone. First the short text of each: when that is too much, those
 * without a problem lose it first, the less serious problem after that. What is left then goes to whole texts.
 */
internal fun shown(
    needs: List<Need>,
    room: Dp,
): List<Shown> {
    val shown = needs.map { Shown.BRIEF }.toMutableList()

    fun fits() = needs.indices.fold(0.dp) { sum, index -> sum + needs[index].width(shown[index]) } <= room
    val leastFirst =
        needs.indices.sortedWith(
            compareBy(
                { needs[it].tone.isProblem },
                { needs[it].tone == Tone.ERROR },
                { -wanted.indexOf(needs[it].kind) },
            ),
        )
    for (index in leastFirst) {
        if (fits()) break
        shown[index] = if (needs[index].tone.isProblem) Shown.MARK else Shown.ICON
    }
    if (shown.any { it != Shown.BRIEF }) return shown
    for (index in needs.indices.sortedBy { wanted.indexOf(needs[it].kind) }) {
        shown[index] = Shown.FULL
        if (!fits()) shown[index] = Shown.BRIEF
    }
    return shown
}

private fun Need.width(shown: Shown): Dp =
    when (shown) {
        Shown.FULL -> inSteps(full)
        Shown.BRIEF -> inSteps(brief)
        Shown.MARK -> STEP
        Shown.ICON -> 0.dp
    }

/** In steps, or the strip would change its texts with every digit of the age, and that is restless to look at. */
private fun inSteps(width: Dp): Dp = STEP * ceil(width / STEP)

private val Tone.isProblem get() = this == Tone.WARN || this == Tone.ERROR

/** What says most while mapping comes first. */
private val wanted = listOf(IndicatorKind.PACKET, IndicatorKind.POSITION, IndicatorKind.LINK, IndicatorKind.UPLOAD)

private const val SEPARATOR = " · "
private const val MARK = "!"
private val AFTER_ICON = 6.dp
private val BETWEEN = 10.dp
private val AT_ENDS = 12.dp
private val STEP = 12.dp

/** Of a long name the beginning will do. */
private val LEAST_NAME = 64.dp

/** From this width on two rows stand side by side. */
private val PAIRS = 600.dp
