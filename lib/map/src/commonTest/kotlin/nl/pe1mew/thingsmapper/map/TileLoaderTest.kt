// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.TileAnswer
import nl.pe1mew.thingsmapper.core.TilePort
import nl.pe1mew.thingsmapper.core.TileValidators
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** TC-MA-03, TC-MA-04, TC-N-06: which tile is asked for, and when; with the time of the test. */
@OptIn(ExperimentalCoroutinesApi::class)
class TileLoaderTest {
    private class Request(
        val at: Duration,
        val tile: String,
        val validators: TileValidators,
    )

    private class Picture(
        val text: String,
    ) : ImageBitmap {
        override val width = 256
        override val height = 256
        override val colorSpace: ColorSpace = ColorSpaces.Srgb
        override val hasAlpha = false
        override val config = ImageBitmapConfig.Argb8888

        override fun readPixels(
            buffer: IntArray,
            startX: Int,
            startY: Int,
            width: Int,
            height: Int,
            bufferOffset: Int,
            stride: Int,
        ) = Unit

        override fun prepareToDraw() = Unit
    }

    private val files = FakeFileSystem()
    private val store = TileStore("/tiles".toPath(), 10_000_000, files)
    private val source = TileSource("https://example.org/{z}/{x}/{y}", Attribution("a test"))
    private val requests = mutableListOf<Request>()
    private val released = mutableListOf<String>()
    private var atOnce = 0
    private var mostAtOnce = 0
    private var answer: (Request) -> TileAnswer = { tile(it.tile) }

    /** The wall clock goes on from here when the app starts again. */
    private var today = 0.days

    private fun tile(
        text: String,
        freshFor: Duration? = null,
        mayStore: Boolean = true,
    ) = TileAnswer.Tile(text.encodeToByteArray(), TileValidators("tag of $text"), freshFor, mayStore)

    private fun TestScope.loader(kept: TileStore? = store): TileLoader {
        val clock =
            object : Clock {
                override fun now() = EpochNanos(today.inWholeNanoseconds + monotonicNanos())

                override fun monotonicNanos() = currentTime.milliseconds.inWholeNanoseconds
            }
        val port =
            object : TilePort {
                override suspend fun get(
                    url: String,
                    validators: TileValidators,
                ): TileAnswer {
                    val request =
                        Request(currentTime.milliseconds, url.removePrefix("https://example.org/"), validators)
                    requests += request
                    mostAtOnce = maxOf(mostAtOnce, ++atOnce)
                    delay(50.milliseconds)
                    atOnce--
                    return answer(request)
                }
            }
        val pictures =
            object : TilePictures {
                override fun decode(
                    bytes: ByteArray,
                    style: MapStyle,
                ) = bytes
                    .decodeToString()
                    .takeIf { "html" !in it }
                    ?.let { Picture(if (style == MapStyle.STANDARD) it else "$it at ${style.name.lowercase()}") }

                override fun release(image: ImageBitmap) {
                    released += (image as Picture).text
                }
            }
        return TileLoader(source, port, kept, clock, StandardTestDispatcher(testScheduler), pictures)
    }

    private fun id(x: Int) = TileId(9, x, 7)

    private fun TileLoader.text(x: Int) = (image(id(x)) as Picture?)?.text

    private fun view(vararg x: Int) = x.map { id(it) }

    /** Runs a map that shows these tiles for some time. */
    private fun TestScope.show(
        loader: TileLoader,
        time: Duration,
        vararg x: Int,
    ) {
        val job = launch { loader.load(MutableStateFlow(view(*x))) }
        advanceTimeBy(time)
        runCurrent()
        job.cancel()
        runCurrent()
    }

    @Test
    fun aTileIsDownloadedOnce() =
        runTest {
            show(loader(), 1.hours, 1, 2, 3)
            assertEquals(listOf("9/1/7", "9/2/7", "9/3/7"), requests.map { it.tile })
            assertEquals(2, mostAtOnce)
            // After a restart they come from the disk
            val later = loader()
            show(later, 1.hours, 3, 2, 1)
            assertEquals(3, requests.size)
            assertEquals("9/2/7", later.text(2))
        }

    @Test
    fun anOldTileIsShownAndAskedForWithItsValidators() =
        runTest {
            show(loader(), 1.seconds, 1)
            today = 8.days
            answer = { TileAnswer.NotModified(1.days) }
            val loader = loader()
            show(loader, 10.milliseconds, 1)
            assertEquals("9/1/7", loader.text(1), "before the server was asked")
            show(loader, 1.hours, 1)
            assertEquals(TileValidators("tag of 9/1/7"), requests.last().validators)
            assertEquals(2, requests.size)
            show(loader(), 1.hours, 1)
            assertEquals(2, requests.size, "checked is as good as new")
            today = 10.days
            answer = { tile("new") }
            val last = loader()
            show(last, 1.hours, 1)
            assertEquals("new", last.text(1))
            assertEquals(3, requests.size)
            assertEquals(listOf("9/1/7"), released, "the picture that was replaced")
        }

    @Test
    fun aMapThatStaysChecksItsTilesWhenTheirTimeIsOver() =
        runTest {
            answer = { tile("a", freshFor = 2.hours) }
            show(loader(), 5.hours, 1)
            assertEquals(3, requests.size)
            requests.clear()
            answer = { tile("b", freshFor = Duration.ZERO) }
            show(loader(), 1.hours, 2)
            assertTrue(requests.size in 11..13, "a server that wants every use checked: ${requests.size}")
        }

    @Test
    fun aTileThatOnlyPassesIsNotDownloaded() =
        runTest {
            val wanted = MutableStateFlow(view(1))
            val job = launch { loader().load(wanted) }
            for (x in 2..20) {
                advanceTimeBy(30.milliseconds)
                wanted.value = view(x)
            }
            advanceTimeBy(1.seconds)
            assertEquals(listOf("9/20/7"), requests.map { it.tile })
            job.cancel()
        }

    @Test
    fun withoutANetworkTheServerIsAskedLessAndLess() =
        runTest {
            answer = { TileAnswer.NoAnswer("no network") }
            val loader = loader()
            show(loader, 1.hours, 1, 2, 3)
            assertTrue(requests.size in 10..40, "${requests.size} requests in an hour")
            assertTrue(requests.count { it.at < 3.seconds } in 2..4, "once more soon")
            // It comes back
            answer = { tile(it.tile) }
            show(loader, 6.minutes, 1, 2, 3)
            assertNotNull(loader.text(3))
        }

    @Test
    fun aRefusalIsRespected() =
        runTest {
            answer = { TileAnswer.Refused(429, retryAfter = 2.hours) }
            show(loader(), 1.hours, 1, 2, 3, 4)
            assertTrue(requests.size <= 2, "${requests.size}")
            requests.clear()
            answer = { if (it.tile == "9/1/7") TileAnswer.Refused(404) else tile(it.tile) }
            val loader = loader()
            show(loader, 10.hours, 1, 2, 3)
            assertEquals(3, requests.size, "a tile that does not exist does not stop the others")
            assertNull(loader.text(1))
            assertEquals("9/3/7", loader.text(3))
        }

    @Test
    fun aPageInsteadOfATileIsNotKept() =
        runTest {
            answer = { tile("<html>log in") }
            show(loader(), 1.minutes, 1, 2, 3, 4)
            assertTrue(requests.size <= 2, "${requests.size}")
            assertEquals(0, store.bytes())
        }

    @Test
    fun whatTheServerForbidsToKeepIsNotOnTheDisk() =
        runTest {
            answer = { tile("secret", mayStore = false) }
            val loader = loader()
            show(loader, 1.minutes, 1)
            assertEquals("secret", loader.text(1))
            assertEquals(0, store.bytes())
        }

    @Test
    fun theMemoryIsLimited() =
        runTest {
            val wanted = MutableStateFlow(view(0))
            val loader = loader()
            val job = launch { loader.load(wanted) }
            for (x in 0..<100) {
                wanted.value = view(x)
                advanceTimeBy(1.seconds)
            }
            val inMemory = (0..<100).filter { loader.image(id(it)) != null }
            assertEquals((100 - LEAST_IN_MEMORY..<100).toList(), inMemory)
            assertEquals((0..<100 - LEAST_IN_MEMORY).map { "9/$it/7" }, released)
            // Back again: from the disk
            wanted.value = view(0)
            advanceTimeBy(1.seconds)
            assertEquals("9/0/7", loader.text(0))
            assertEquals(100, requests.size)
            job.cancel()
        }

    @Test
    fun aDiskThatCannotBeWrittenIsNoReasonToShowNothing() =
        runTest {
            val loader = loader(kept = null)
            show(loader, 1.minutes, 1)
            assertEquals("9/1/7", loader.text(1))
        }

    /** TC-MA-16: also without a network. */
    @Test
    fun anotherStyleComesFromTheDisk() =
        runTest {
            val wanted = MutableStateFlow(view(1, 2))
            val loader = loader()
            val job = launch { loader.load(wanted) }
            advanceTimeBy(1.seconds)
            wanted.value = view(2, 3)
            advanceTimeBy(1.seconds)
            assertEquals(3, requests.size)
            answer = { TileAnswer.NoAnswer("no network") }
            loader.style = MapStyle.NIGHT
            assertEquals("9/2/7", loader.text(2), "the old picture until the new one is there")
            advanceTimeBy(1.seconds)
            assertEquals(listOf("9/2/7 at night", "9/3/7 at night"), listOf(loader.text(2), loader.text(3)))
            assertNull(loader.text(1), "what is not in view would show in the wrong style")
            assertEquals(setOf("9/1/7", "9/2/7", "9/3/7"), released.toSet())
            wanted.value = view(1)
            advanceTimeBy(1.seconds)
            assertEquals("9/1/7 at night", loader.text(1))
            loader.style = MapStyle.STANDARD
            advanceTimeBy(1.seconds)
            assertEquals("9/1/7", loader.text(1))
            assertEquals(3, requests.size)
            job.cancel()
        }

    @Test
    fun aTileThatMayNotBeKeptIsGotAgainForAnotherStyle() =
        runTest {
            answer =
                { if (it.validators == TileValidators()) tile("a", mayStore = false) else TileAnswer.NotModified(null) }
            val loader = loader()
            val job = launch { loader.load(MutableStateFlow(view(1))) }
            advanceTimeBy(1.seconds)
            loader.style = MapStyle.GREY
            advanceTimeBy(1.seconds)
            assertEquals("a at grey", loader.text(1))
            assertEquals(2, requests.size)
            job.cancel()
        }

    @Test
    fun onlyTheStandardMapFollowsTheTheme() {
        assertEquals(
            listOf(MapStyle.NIGHT, MapStyle.GREY, MapStyle.NIGHT, MapStyle.STANDARD),
            BaseMap.entries.map { it.style(darkTheme = true) },
        )
        assertEquals(
            listOf(MapStyle.STANDARD, MapStyle.GREY, MapStyle.NIGHT, MapStyle.STANDARD),
            BaseMap.entries.map { it.style(darkTheme = false) },
        )
    }
}
