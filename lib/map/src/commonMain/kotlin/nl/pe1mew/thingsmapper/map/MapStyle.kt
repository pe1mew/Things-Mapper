// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint

/** What the user chooses in the sheet *Map layers* (04 GUI design, SCR-02). */
public enum class BaseMap {
    STANDARD,
    GREY,
    NIGHT,
    OWN,
    ;

    /** With a dark theme the standard map does not dazzle; the other choices stay as they are (GUI-OP-12). */
    public fun style(darkTheme: Boolean): MapStyle =
        when (this) {
            STANDARD -> if (darkTheme) MapStyle.NIGHT else MapStyle.STANDARD
            GREY -> MapStyle.GREY
            NIGHT -> MapStyle.NIGHT
            OWN -> MapStyle.STANDARD
        }
}

/**
 * How the tiles look (FDS-8.2), all made of the same tiles. The [colours] of what lies on them go with it, not with
 * the theme, so that an outline stands out against the map. The ground shows where no tile is yet.
 */
public enum class MapStyle(
    public val colours: MapColours,
    ground: Long,
    private val matrix: ColorMatrix? = null,
) {
    STANDARD(MapColours.DAY, ground = 0xFFF2EFE9),
    GREY(MapColours.DAY, ground = 0xFFEFEFEF, ColorMatrix().apply { setToSaturation(0f) }),
    NIGHT(MapColours.NIGHT, ground = 0xFF201E19, nightMatrix()),
    ;

    internal val ground = Color(ground)

    /** The tile in this style. Done once per tile, because a filter in every frame is slow without a graphics chip. */
    internal fun applyTo(tile: ImageBitmap): ImageBitmap {
        if (matrix == null) return tile
        val image = ImageBitmap(tile.width, tile.height)
        Canvas(image).drawImage(tile, Offset.Zero, Paint().apply { colorFilter = ColorFilter.colorMatrix(matrix) })
        tile.release()
        return image.finished()
    }
}

// The share of each colour in the brightness (ITU-R BT.709)
private const val RED = 0.2126f
private const val GREEN = 0.7152f
private const val BLUE = 0.0722f

/** White becomes this dark, and black this much lighter than that. */
private const val DARKEST = 0.07f
private const val RANGE = 0.75f
private const val FULL = 255f

/** Light becomes dark and the other way round, and every hue stays: `c - 2 * brightness + 1`, not as bright. */
private fun nightMatrix(): ColorMatrix {
    val shares = floatArrayOf(RED, GREEN, BLUE)
    val matrix = ColorMatrix()
    for (row in shares.indices) {
        for (column in shares.indices) {
            matrix[row, column] = RANGE * ((if (row == column) 1f else 0f) - 2 * shares[column])
        }
        matrix[row, shares.size + 1] = FULL * (DARKEST + RANGE)
    }
    return matrix
}
