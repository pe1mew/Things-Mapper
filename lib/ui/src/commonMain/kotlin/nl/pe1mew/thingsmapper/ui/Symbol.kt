// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The icons of the drawings in `design/gui`: lines in a square of 24, with its centre at 0,0. */
internal enum class Symbol(
    lines: String,
    width: Float = 1.9f,
) {
    LINK("M-9 4V-1M-3 4V-5M3 4V-8M9 4V-2", width = 2.2f),
    UPLOAD("M0 7V-7M-5 -2L0 -7L5 -2M-8 9H8", width = 2.2f),
    POSITION(
        "M0 9C-6 2 -7 -1 -7 -3A7 7 0 1 1 7 -3C7 -1 6 2 0 9Z" +
            "M2.5 -3A2.5 2.5 0 1 1 -2.5 -3A2.5 2.5 0 1 1 2.5 -3",
        width = 2.2f,
    ),
    PACKET("M-8 -5H8V6H-8ZM-8 -5L0 1L8 -5", width = 2.2f),
    MAP("M-9 -6L-3 -9L3 -6L9 -9V6L3 9L-3 6L-9 9ZM-3 -9V6M3 -6V9"),
    DRIVE("M9 0A9 9 0 1 1 -9 0A9 9 0 1 1 9 0M-8.6 -1.5H8.6M0 -1.5V9"),
    SESSIONS("M-9 -6H-8M-4 -6H9M-9 0H-8M-4 0H9M-9 6H-8M-4 6H9"),
    MORE("M-7 0H-6.9M0 0H.1M7 0H7.1", width = 3.6f),
    PROFILES("M-8 -6H8V6H-8ZM-5 2H1M-5 -2H5"),
    STATISTICS("M-8 8V0M-2 8V-8M4 8V-3M9 8V3"),
    DIAGNOSTICS("M-10 0H-5L-2 -7L2 7L5 0H10"),
    SETTINGS(
        "M-1.6 -6.4L-1.5 -9.3L1.5 -9.3L1.6 -6.4L3.4 -5.7L5.5 -7.6L7.6 -5.5L5.7 -3.4L6.4 -1.6L9.3 -1.5L9.3 1.5" +
            "L6.4 1.6L5.7 3.4L7.6 5.5L5.5 7.6L3.4 5.7L1.6 6.4L1.5 9.3L-1.5 9.3L-1.6 6.4L-3.4 5.7L-5.5 7.6L-7.6 5.5" +
            "L-5.7 3.4L-6.4 1.6L-9.3 1.5L-9.3 -1.5L-6.4 -1.6L-5.7 -3.4L-7.6 -5.5L-5.5 -7.6L-3.4 -5.7Z" +
            "M3 0A3 3 0 1 1 -3 0A3 3 0 1 1 3 0",
        width = 1.6f,
    ),
    ALERTS("M-7 5H7L5 2V-2A5 5 0 0 0 -5 -2V2ZM0 -7V-8.5M-2 8H2", width = 2f),
    DISPLAY("M-9 -7H9V5H-9ZM0 5V9M-4 9H4"),
    WARNING("M0 -8L9 8H-9ZM0 -2V3M0 5.9V6", width = 2f),
    FOLD_OUT("M-6 -3L0 3L6 -3"),
    FOLD_IN("M-6 3L0 -3L6 3"),
    LAYERS("M0 -8L9 -3L0 2L-9 -3ZM-9 2L0 7L9 2", width = 1.8f),
    TICK("M-6 0L-2 5L7 -5", width = 2.4f),
    CLOSE("M-5 -5L5 5M5 -5L-5 5"),
    BACK("M8 0H-8M-2 -6L-8 0L-2 6", width = 2.2f),
    NEXT("M-3 -6L3 0L-3 6", width = 2.2f),
    OUTSIDE("M-2 -7H-8V8H7V2M2 -8H8V-2M8 -8L-1 1", width = 2.2f),
    ABOUT("M9 0A9 9 0 1 1 -9 0A9 9 0 1 1 9 0M0 -1V4.5M0 -4.6V-4.5", width = 2f),
    ACTIONS("M0 -7V-6.9M0 0V.1M0 7V7.1", width = 3.6f),
    LOCKED("M-7 -1H7V9H-7ZM-4 -1V-5A4 4 0 0 1 4 -5V-1", width = 2f),
    UNLOCKED("M-7 -1H7V9H-7ZM-4 -1V-6A4 4 0 0 1 3.4 -8", width = 2f),
    START("M-5 -8L8 0L-5 8Z", width = 2.2f),
    STOP("M-7 -7H7V7H-7Z", width = 2.2f),
    SHOWN("M-10 0C-6 -7 6 -7 10 0C6 7 -6 7 -10 0ZM3 0A3 3 0 1 1 -3 0A3 3 0 1 1 3 0", width = 2f),
    HIDDEN("M-10 0C-6 -7 6 -7 10 0C6 7 -6 7 -10 0ZM3 0A3 3 0 1 1 -3 0A3 3 0 1 1 3 0M-8 8L8 -8", width = 2f),
    LISTEN(
        "M9 0A9 9 0 1 1 -9 0A9 9 0 1 1 9 0M5 0A5 5 0 1 1 -5 0A5 5 0 1 1 5 0" +
            "M1 0A1 1 0 1 1 -1 0A1 1 0 1 1 1 0",
        width = 1.8f,
    ),
    ;

    val vector: ImageVector by lazy {
        ImageVector
            .Builder(name, SIZE.dp, SIZE.dp, SIZE, SIZE)
            .addGroup(translationX = SIZE / 2, translationY = SIZE / 2)
            .addPath(
                addPathNodes(lines),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ).clearGroup()
            .build()
    }
}

private const val SIZE = 24f
