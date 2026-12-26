// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import nl.pe1mew.thingsmapper.testing.Golden
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.coroutines.CoroutineContext
import kotlin.test.BeforeTest
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private val LONGEST = 5.seconds

/** Longer than the map waits before it draws a picture again. */
private const val CALM = 15
private const val STEP_MS = 10L
private const val FONT = "org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf"

/** Runs the work of a scene between its frames, as a window does; by itself a scene changes on any thread. */
private class OneThread : CoroutineDispatcher() {
    private val waiting = ConcurrentLinkedQueue<Runnable>()

    override fun dispatch(
        context: CoroutineContext,
        block: Runnable,
    ) {
        waiting += block
    }

    fun runWhatWaits() = generateSequence(waiting::poll).forEach { it.run() }
}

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

    internal class Display(
        val size: Pair<Int, Int>,
        val fontScale: Float = 1f,
        val measures: Measures = Measures.USUAL,
    )

    internal fun compare(
        name: String,
        size: Pair<Int, Int>,
        fontScale: Float = 1f,
        measures: Measures = Measures.USUAL,
        content: @Composable () -> Unit,
    ) = compare(name, Display(size, fontScale, measures), null, content)

    /** [isReady] is false while something is being drawn in the background. */
    internal fun compare(
        name: String,
        display: Display,
        isReady: (() -> Boolean)?,
        content: @Composable () -> Unit,
    ) = inLanguage("en") {
        val size = display.size
        for ((time, isDark) in listOf("day" to false, "night" to true)) {
            fun draw(base: TextStyle): Bitmap {
                val thread = OneThread()
                val scene =
                    ImageComposeScene(
                        size.first,
                        size.second,
                        Density(1f, display.fontScale),
                        coroutineContext = thread,
                    ) {
                        ThingsTheme(isDark, display.measures, base) {
                            // The font for ids is another one on every system
                            CompositionLocalProvider(LocalIdFont provides checkNotNull(base.fontFamily)) {
                                Box(Modifier.fillMaxSize().background(LocalColours.current.outline)) { content() }
                            }
                        }
                    }
                var time = 0L

                fun frame(): Image {
                    thread.runWhatWaits()
                    return scene.render(time).also { time += 100_000_000L }
                }
                val latest = TimeSource.Monotonic.markNow() + LONGEST
                // Several, for what changes only after the first frame, such as the label of a field
                var image = (0..9).map { frame() }.last()
                // Ready for a whole while: what is drawn may lead to another drawing
                var calm = 0
                while (isReady != null && calm < CALM && latest.hasNotPassedNow()) {
                    calm = if (isReady()) calm + 1 else 0
                    Thread.sleep(STEP_MS)
                    image = frame()
                }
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
