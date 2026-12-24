// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.FontHinting
import androidx.compose.ui.text.FontRasterizationSettings
import androidx.compose.ui.text.FontSmoothing
import androidx.compose.ui.text.PlatformParagraphStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Density
import nl.pe1mew.thingsmapper.testing.Golden
import org.jetbrains.skia.Bitmap
import kotlin.test.BeforeTest

private const val FONT = "org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf"

/** Draws parts of the screens in memory, by day and by night, and compares them with approved pictures. */
abstract class ScreenPicture {
    /** Compose knows its settings for letters only after a window of it has been made. */
    @BeforeTest
    fun prepareCompose() = ImageComposeScene(1, 1).close()

    /** The same letters on every computer, without what each system does to them. */
    @OptIn(ExperimentalTextApi::class)
    private val letters: TextStyle by lazy {
        val font = checkNotNull(javaClass.classLoader.getResourceAsStream(FONT)).use { it.readBytes() }
        val plain =
            FontRasterizationSettings(
                FontSmoothing.AntiAlias,
                FontHinting.None,
                subpixelPositioning = true,
                autoHintingForced = false,
            )
        TextStyle(
            fontFamily = FontFamily(Font("LiberationSans", font)),
            platformStyle = PlatformTextStyle(null, PlatformParagraphStyle(plain)),
        )
    }

    internal fun compare(
        name: String,
        size: Pair<Int, Int>,
        fontScale: Float = 1f,
        measures: Measures = Measures.USUAL,
        content: @Composable () -> Unit,
    ) = inLanguage("en") {
        for ((time, isDark) in listOf("day" to false, "night" to true)) {
            fun draw(base: TextStyle): Bitmap {
                val scene =
                    ImageComposeScene(size.first, size.second, Density(1f, fontScale)) {
                        ThingsTheme(isDark, measures, base) {
                            Box(Modifier.fillMaxSize().background(LocalColours.current.outline)) { content() }
                        }
                    }
                // Once more for what changes only after the first frame, such as the label of a field
                val image = (0..9).map { scene.render(it * 100_000_000L) }.last()
                return Bitmap.makeFromImage(image).also { scene.close() }
            }
            val image = draw(letters)
            // Where the ground of the letters is seen, there are letters. Inside a thick stroke it is not seen,
            // but beside it.
            val marked = draw(letters.copy(background = Color.Magenta))
            Golden.compareWithLetters("$name-$time", image) { at ->
                val columns = (at.x - 1..at.x + 1).filter { it in 0..<size.first }
                val rows = (at.y - 1..at.y + 1).filter { it in 0..<size.second }
                rows.any { y -> columns.any { x -> marked.getColor(x, y) != image.getColor(x, y) } }
            }
        }
    }
}
