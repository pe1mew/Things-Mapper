// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val OPACITY = 0.88f
private val TEXT_SIZE = 12.sp
private val TAP_HEIGHT = 48.dp

/** Whose map it is; [url] is the page about its licence. */
public data class Attribution(
    val text: String,
    val url: String? = null,
) {
    init {
        require(text.isNotBlank()) { "a map names its source" }
        require(url == null || url.startsWith("https://")) { "the page of the source needs https" }
    }
}

/**
 * The strip along the lower edge of the map that names its source (04 GUI design, SCR-02). It is part of the map, so
 * that no screen can leave it out (REQ-F-061). The text can be tapped up to 48 dp from the edge, the rest is map.
 */
@Composable
internal fun Credit(
    attribution: Attribution,
    colours: MapColours,
    modifier: Modifier,
    openPage: ((String) -> Unit)?,
) {
    val url = attribution.url
    val browser = LocalUriHandler.current
    val open = openPage ?: { browser.tryToOpen(it) }
    Layout(
        {
            Box(Modifier.background(colours.surface.copy(alpha = OPACITY)))
            BasicText(
                attribution.text,
                (if (url == null) Modifier else Modifier.clearAndSetSemantics { }).padding(8.dp, 1.dp),
                TextStyle(colours.outline, TEXT_SIZE),
            )
            if (url != null) {
                Box(
                    Modifier
                        .semantics { contentDescription = attribution.text }
                        .clickable(role = Role.Button) { open(url) },
                )
            }
        },
        // The lower corners of a phone are round, or belong to the system
        modifier.windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
        ),
    ) { parts, limits ->
        val text = parts[1].measure(limits.copy(minWidth = 0, minHeight = 0))
        val width = limits.maxWidth
        val height = if (url == null) text.height else maxOf(text.height, TAP_HEIGHT.roundToPx())
        val strip = parts[0].measure(Constraints.fixed(width, text.height))
        val tap = parts.getOrNull(2)?.measure(Constraints.fixed(text.width, height))
        layout(width, height) {
            strip.place(0, height - text.height)
            text.place(width - text.width, height - text.height)
            tap?.place(width - text.width, 0)
        }
    }
}

/** A system may have no browser. */
private fun UriHandler.tryToOpen(url: String) = runCatching { openUri(url) }.getOrDefault(Unit)
