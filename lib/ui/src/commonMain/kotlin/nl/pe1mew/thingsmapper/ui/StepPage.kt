// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.OnboardingStep
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.back
import nl.pe1mew.thingsmapper.ui.resources.step_of
import org.jetbrains.compose.resources.stringResource

/** One of the four steps, with how far it is; the room of the system's bars is its own. */
@Composable
internal fun StepPage(
    step: OnboardingStep,
    title: String,
    /** Null on the first one. */
    onBack: (() -> Unit)?,
    foot: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) = Column(Modifier.fillMaxSize().background(LocalColours.current.surface).pointerInput(Unit) {}) {
    val bars = WindowInsets.safeDrawing
    val sides = bars.only(WindowInsetsSides.Horizontal)
    StepHead(step.main.ordinal(), onBack, Modifier.windowInsetsPadding(sides.union(bars.only(WindowInsetsSides.Top))))
    Page(null, sides.union(bars.only(WindowInsetsSides.Bottom)).asPaddingValues(), foot = foot) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        content()
    }
}

private fun OnboardingStep.ordinal(): Int = OnboardingStep.entries.count { it.main == it && it <= this }

private val STEPS = OnboardingStep.entries.count { it.main == it } - 1

@Composable
private fun ColumnScope.StepHead(
    number: Int,
    onBack: (() -> Unit)?,
    modifier: Modifier,
) = Column(modifier.align(Alignment.CenterHorizontally).widthIn(max = WIDEST).padding(horizontal = SIDE)) {
    val colours = LocalColours.current
    val words = stringResource(Res.string.step_of, "$number", "$STEPS")
    Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(4.dp)) {
        repeat(STEPS) {
            val colour = if (it < number) colours.primary else colours.outline
            Box(Modifier.weight(1f).height(4.dp).background(colour, CircleShape))
        }
    }
    Row(Modifier.heightIn(min = LocalMeasures.current.target), verticalAlignment = Alignment.CenterVertically) {
        onBack?.let {
            // Its lines stand in line with the text below
            IconButton(it, Modifier.offset(x = -SIDE).size(LocalMeasures.current.target)) {
                Icon(Symbol.BACK.vector, stringResource(Res.string.back))
            }
        }
        val style = MaterialTheme.typography.bodyMedium
        Text(words, Modifier.weight(1f), colours.onSurfaceVariant, textAlign = TextAlign.End, style = style)
    }
}

private val WIDEST = 640.dp
private val SIDE = 16.dp
