// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** An indicator over the whole width in the style *Drive bar*. The name gives way, never the state. */
@Composable
internal fun DriveBar(
    indicator: Indicator,
    modifier: Modifier = Modifier,
) = Bar(indicator.spoken(), modifier) {
    BarIcon(indicator.kind.icon)
    Box(Modifier.weight(1f)) { Words(indicator) }
    Dot(indicator.tone)
}

/** How long the session runs, and what waits for upload. */
@Composable
internal fun SessionAndUpload(
    state: HomeState,
    modifier: Modifier = Modifier,
) {
    val upload = state.indicators.find { it.kind == IndicatorKind.UPLOAD }
    Bar(listOfNotNull(state.session?.text?.text(), upload?.spoken()).joinToString("; "), modifier) {
        BarIcon(Symbol.SESSIONS)
        Text(state.runningText(), style = driveStyle(), maxLines = 1)
        Box(Modifier.weight(1f), Alignment.CenterEnd) {
            upload?.let { ShrinkingText(it.state.text(), driveStyle()) }
        }
        upload?.let { Dot(it.tone) }
    }
}

@Composable
internal fun RunningBar(
    state: HomeState,
    modifier: Modifier = Modifier,
) = Bar(
    state.session
        ?.text
        ?.text()
        .orEmpty(),
    modifier,
) {
    BarIcon(Symbol.SESSIONS)
    Text(state.runningText(), style = driveStyle(), maxLines = 1)
}

@Composable
internal fun UploadBar(
    state: HomeState,
    modifier: Modifier = Modifier,
) {
    state.indicators.find { it.kind == IndicatorKind.UPLOAD }?.let { DriveBar(it, modifier) }
}

@Composable
private fun Bar(
    spoken: String,
    modifier: Modifier,
    content: @Composable RowScope.() -> Unit,
) = LimitedLetters {
    Row(
        modifier
            .background(LocalColours.current.card, RoundedCornerShape(10.dp))
            .heightIn(min = HEIGHT)
            .padding(horizontal = 10.dp)
            .clearAndSetSemantics { contentDescription = spoken },
        Arrangement.spacedBy(8.dp),
        Alignment.CenterVertically,
        content,
    )
}

@Composable
private fun Words(indicator: Indicator) =
    BoxWithConstraints {
        val style = driveStyle()
        val state = indicator.state.text()
        val behind = SEPARATOR + state
        val width = rememberTextMeasurer().measure(behind, style, maxLines = 1).size.width
        val isNamed = with(LocalDensity.current) { maxWidth - width.toDp() } >= LEAST_NAME
        Row {
            if (indicator.name != null && isNamed) {
                Text(indicator.name, Modifier.weight(1f, fill = false), style = style, maxLines = 1, overflow = CUT)
                Text(behind, style = style, maxLines = 1)
            } else {
                ShrinkingText(state, style)
            }
        }
    }

@Composable
private fun HomeState.runningText() = live.running?.let { time(it).text() } ?: NOTHING

@Composable
private fun BarIcon(symbol: Symbol) =
    Icon(symbol.vector, null, Modifier.size(24.dp), LocalColours.current.onSurfaceVariant)

@Composable
private fun Dot(tone: Tone) = Box(Modifier.size(16.dp).background(LocalColours.current.of(tone), CircleShape))

@Composable
private fun driveStyle(): TextStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 24.sp, lineHeight = 32.sp)

private const val NOTHING = "—"
private const val SEPARATOR = " · "
private val CUT = TextOverflow.Ellipsis
private val HEIGHT = 44.dp

/** With less than this nothing of a name can be recognised. */
private val LEAST_NAME = 56.dp
