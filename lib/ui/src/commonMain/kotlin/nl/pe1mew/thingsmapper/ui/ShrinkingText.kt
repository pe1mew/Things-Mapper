// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

/** One line that becomes a little smaller where it does not fit, before anything is cut off. */
@Composable
internal fun ShrinkingText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val sizes = TextAutoSize.StepBased(style.fontSize * SMALLEST, style.fontSize, STEP)
    Text(text, modifier, autoSize = sizes, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

private const val SMALLEST = 0.7f
private val STEP = 0.5.sp
