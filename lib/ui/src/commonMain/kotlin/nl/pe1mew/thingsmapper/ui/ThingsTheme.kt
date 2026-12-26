// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import nl.pe1mew.thingsmapper.core.Theme
import kotlin.math.ceil

internal val LocalColours = staticCompositionLocalOf { Colours.LIGHT }

/** For ids, where every character counts. */
internal val LocalIdFont = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }

/** Whether a theme is dark, where [auto] is what the shell sees of the system, the car or the sun (FDS-12.3). */
internal fun Theme.isDark(auto: Boolean): Boolean =
    when (this) {
        Theme.LIGHT -> false
        Theme.DARK -> true
        Theme.AUTO -> auto
    }

/** The look of everything in it. [base] has the font, for the tests; by default it is that of the system. */
@Composable
internal fun ThingsTheme(
    isDark: Boolean,
    measures: Measures = Measures.USUAL,
    base: TextStyle = TextStyle.Default,
    content: @Composable () -> Unit,
) {
    val colours = if (isDark) Colours.DARK else Colours.LIGHT
    MaterialTheme(colours.scheme(), typography = typography(base, measures.letters)) {
        CompositionLocalProvider(
            LocalColours provides colours,
            LocalMeasures provides measures,
            LocalContentColor provides colours.onSurface,
            content = content,
        )
    }
}

/** For the elements of Material: the tokens, and nothing of the wallpaper of the phone. */
private fun Colours.scheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary,
        onPrimaryContainer = onPrimary,
        secondary = primary,
        onSecondary = onPrimary,
        secondaryContainer = outline,
        onSecondaryContainer = onSurface,
        background = surface,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = card,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = card,
        surfaceContainerLowest = card,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        surfaceContainerHighest = card,
        outline = onSurfaceVariant,
        outlineVariant = outline,
        error = error,
        onError = surface,
    )
}

/** The scale of 04 GUI design, section 2.2; the large figures of drive view and kiosk come with their screens. */
private fun typography(
    base: TextStyle,
    letters: Letters,
): Typography {
    val figures = base.copy(fontFeatureSettings = "tnum") // no text

    fun style(
        size: Int,
        weight: FontWeight = FontWeight.Normal,
    ) = figures.copy(fontSize = size.sp, lineHeight = lineOf(size).sp, fontWeight = weight)

    val headline = style(letters.headline, FontWeight.Bold)
    val title = style(letters.title, FontWeight.Bold)
    val smallBody = style(letters.small)
    val bold = style(letters.small, FontWeight.Bold)
    val label = style(letters.label)
    return Typography(
        headlineLarge = headline,
        headlineMedium = headline,
        headlineSmall = headline,
        titleLarge = title,
        titleMedium = title,
        titleSmall = bold,
        bodyLarge = style(letters.body),
        bodyMedium = smallBody,
        bodySmall = smallBody,
        labelLarge = bold,
        labelMedium = label,
        labelSmall = label,
    )
}

/** The height of a line: 9/7 of that of the letters, rounded up to a multiple of 4. */
private fun lineOf(size: Int) = LINE_STEP * ceil(size * LINE / LINE_STEP).toInt()

private const val LINE = 9 / 7f
private const val LINE_STEP = 4
