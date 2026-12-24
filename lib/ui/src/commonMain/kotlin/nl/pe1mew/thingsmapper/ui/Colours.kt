// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import nl.pe1mew.thingsmapper.core.LevelClass

/** The colour tokens of 04 GUI design, section 2.1. */
@Suppress("LongParameterList") // One for each token
@Immutable
internal class Colours(
    val isDark: Boolean,
    val primary: Color,
    val onPrimary: Color,
    val stop: Color,
    val onStop: Color,
    /** Backgrounds. */
    val surface: Color,
    /** Cards and indicators. */
    val card: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val ok: Color,
    val okText: Color,
    val warn: Color,
    val warnText: Color,
    val error: Color,
    val off: Color,
) {
    /** For a dot, an icon or an outline. */
    fun of(tone: Tone): Color =
        when (tone) {
            Tone.NEUTRAL -> off
            Tone.OK -> ok
            Tone.WARN -> warn
            Tone.ERROR -> error
        }

    companion object {
        val LIGHT =
            Colours(
                isDark = false,
                primary = Color(0xFF0E7C86),
                onPrimary = Color(0xFFFFFFFF),
                stop = Color(0xFFC2410C),
                onStop = Color(0xFFFFFFFF),
                surface = Color(0xFFFAFAFA),
                card = Color(0xFFFFFFFF),
                onSurface = Color(0xFF1B1F23),
                onSurfaceVariant = Color(0xFF4B5563),
                outline = Color(0xFFC7CCD1),
                ok = Color(0xFF1E8E3E),
                okText = Color(0xFF187733),
                warn = Color(0xFFB26A00),
                warnText = Color(0xFF8F5500),
                error = Color(0xFFB3261E),
                off = Color(0xFF6B7280),
            )
        val DARK =
            Colours(
                isDark = true,
                primary = Color(0xFF5FD3D9),
                onPrimary = Color(0xFF00363B),
                stop = Color(0xFFFF9F6E),
                onStop = Color(0xFF3B1200),
                surface = Color(0xFF121417),
                card = Color(0xFF1C1F24),
                onSurface = Color(0xFFE6E8EB),
                onSurfaceVariant = Color(0xFF9AA1AA),
                outline = Color(0xFF3A4048),
                ok = Color(0xFF5BD37A),
                okText = Color(0xFF5BD37A),
                warn = Color(0xFFFFC24D),
                warnText = Color(0xFFFFC24D),
                error = Color(0xFFFF7A70),
                off = Color(0xFF9AA1AA),
            )
    }
}

/** What a colour says of a state; the words always say it too. */
internal enum class Tone {
    /** Off, unknown or nothing to judge. */
    NEUTRAL,
    OK,
    WARN,
    ERROR,
}

/** The colour of the legend, the same by day and by night (REQ-F-040); it needs an outline. */
internal val LevelClass.colour: Color get() = Color(rgb).copy(alpha = 1f)
