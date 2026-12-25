// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import nl.pe1mew.thingsmapper.core.TargetId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What a user can do on the foundation of the screens. */
@OptIn(ExperimentalTestApi::class)
class ScreenTest {
    private fun onScreen(test: ComposeUiTest.() -> Unit) = inLanguage("en") { runComposeUiTest(block = test) }

    private val session = SessionLine(Phrase.Verbatim("Mapping · 42 min"), Tone.OK)

    @Composable
    private fun Screens(
        screen: Screen,
        room: PaddingValues,
    ) {
        var count by rememberSaveable { mutableIntStateOf(0) }
        Box(Modifier.fillMaxSize()) {
            Text("$screen $count, ${room.calculateTopPadding()}", Modifier.clickable { count++ })
        }
    }

    /** TC-IS-07: the bar on every screen without *Start* and *Stop*; a tap opens the map. */
    @Test
    fun theSessionBarOpensTheMap() =
        onScreen {
            setContent {
                ThingsTheme(isDark = false) {
                    AppNavigation(
                        false,
                        session,
                        Modifier.size(360.dp, 640.dp),
                    ) { screen, place -> Screens(screen, place.room) }
                }
            }
            onAllNodesWithText("Open map").assertCountEquals(0)
            onNodeWithText("Drive").performClick()
            onAllNodesWithText("Open map").assertCountEquals(0)
            for (screen in listOf("Sessions", "More")) {
                onNodeWithText(screen).performClick()
                onNodeWithText(screen).assertIsSelected()
                onNodeWithText("Mapping · 42 min").performClick()
                onNodeWithText("MAP", substring = true).assertExists()
            }
        }

    /** TC-SO-05: the screen that is open and what is in it stay when the theme changes. */
    @Test
    fun aNewThemeLeavesTheScreenAsItIs() =
        onScreen {
            var isDark by mutableStateOf(false)
            var colours: Colours? = null
            setContent {
                ThingsTheme(isDark) {
                    colours = LocalColours.current
                    AppNavigation(
                        false,
                        session,
                        Modifier.size(360.dp, 640.dp),
                    ) { screen, place -> Screens(screen, place.room) }
                }
            }
            onNodeWithText("Sessions").performClick()
            onNodeWithText("SESSIONS 0", substring = true).performClick()
            assertEquals(Colours.LIGHT, colours)
            isDark = true
            onNodeWithText("SESSIONS 1", substring = true).assertExists()
            assertEquals(Colours.DARK, colours)
        }

    @Test
    fun aScreenKeepsWhatWasOpenInIt() =
        onScreen {
            setContent {
                ThingsTheme(isDark = false) {
                    AppNavigation(
                        false,
                        null,
                        Modifier.size(1024.dp, 600.dp),
                    ) { screen, place -> Screens(screen, place.room) }
                }
            }
            onNodeWithText("Profiles").performClick()
            onNodeWithText("PROFILES 0", substring = true).performClick()
            onNodeWithText("Diagnostics").performClick()
            onNodeWithText("DIAGNOSTICS 0", substring = true).assertExists()
            onNodeWithText("Profiles").performClick()
            onNodeWithText("PROFILES 1", substring = true).assertExists()
        }

    @Test
    fun theKioskGoesBackToTheMap() =
        onScreen {
            setContent {
                ThingsTheme(isDark = true, Measures.KIOSK) {
                    AppFrame(FrameState(AppLayout.KIOSK, Screen.SETTINGS, session), { opened = it }, noInsets) {}
                }
            }
            onNodeWithText("Back to the map").assertTarget(64).performClick()
            assertEquals(Screen.MAP, opened)
            opened = null
            onNodeWithText("Mapping · 42 min").assertTarget(64).performClick()
            assertEquals(Screen.MAP, opened)
        }

    private var opened: Screen? = null
    private val noInsets = WindowInsets(0, 0, 0, 0)

    /** TC-MA-20, for the frame: nothing under the bars of the system or a camera at either side. */
    @Test
    fun theFrameKeepsClearOfTheSystem() =
        onScreen {
            val insets = WindowInsets(left = 40, top = 24, right = 56, bottom = 48)
            var layout by mutableStateOf(AppLayout.PHONE)
            var room = PaddingValues(0.dp)
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    ThingsTheme(isDark = false) {
                        Box(Modifier.size(1000.dp, 600.dp)) {
                            AppFrame(FrameState(layout, Screen.SETTINGS, session), {}, insets) { room = it }
                        }
                    }
                }
            }
            for (each in listOf(AppLayout.PHONE, AppLayout.DESKTOP)) {
                layout = each
                waitForIdle()
                val controls = onAllNodes(hasClickAction()).fetchSemanticsNodes()
                assertTrue(controls.size > Screen.bar.size)
                for (node in controls) {
                    val name = "$each: ${node.config.getOrNull(SemanticsProperties.Text)} at ${node.boundsInRoot}"
                    with(node.boundsInRoot) {
                        assertTrue(left >= 40 && top >= 0 && right <= 1000 - 56 && bottom <= 600 - 48, name)
                    }
                }
                assertEquals(24.dp, room.calculateTopPadding())
            }
        }

    /** REQ-NF-030, for every control of the foundation. */
    private fun SemanticsNodeInteraction.assertTarget(least: Int): SemanticsNodeInteraction {
        val bounds = getUnclippedBoundsInRoot()
        assertTrue(bounds.width >= least.dp && bounds.height >= least.dp, "$bounds")
        return this
    }

    @Test
    fun theBarFoldsOutAndARowOpensItsDetail() =
        onScreen {
            val opened = mutableListOf<IndicatorKind>()
            val link = Indicator(IndicatorKind.LINK, Phrase.Verbatim("connected"), Tone.OK, "my-app")
            val upload = Indicator(IndicatorKind.UPLOAD, Phrase.Verbatim("queue 0"), Tone.OK)
            setContent {
                ThingsTheme(isDark = false) { IndicatorBar(listOf(link, upload), { opened += it }) }
            }
            val bar = onNodeWithContentDescription("Connection, my-app, connected; Upload, queue 0")
            onNodeWithContentDescription("Upload, queue 0").assertDoesNotExist()
            bar.assertTarget(48).performClick()
            onNodeWithContentDescription("Connection, my-app, connected").assertTarget(48).performClick()
            onNodeWithContentDescription("Upload, queue 0").assertTarget(48).performClick()
            assertEquals(listOf(IndicatorKind.LINK, IndicatorKind.UPLOAD), opened)
            bar.performClick()
            onNodeWithContentDescription("Upload, queue 0").assertDoesNotExist()
        }

    /** TC-IS-07: one banner at a time with the number of the others, and all of them after a tap. */
    @Test
    fun bannersShowOneAtATime() =
        onScreen {
            val retry = BannerButton(Phrase.Verbatim("Retry now"), HomeEvent.RetryNow(TargetId.CUSTOM))
            val banners =
                listOf(BannerKind.POINTS_HIDDEN, BannerKind.UPLOAD_PAUSED, BannerKind.LINK_DOWN, BannerKind.NO_POSITION)
                    .map { Banner(BannerKey(it), Phrase.Verbatim("$it"), buttons = listOf(retry)) }
            var event: HomeEvent? = null
            var queue by mutableStateOf(BannerQueue().with(banners))
            setContent {
                ThingsTheme(isDark = false) {
                    BannerHost(queue, {
                        if (it is HomeEvent.Close) {
                            queue =
                                queue.without(it.banner)
                        } else {
                            event = it
                        }
                    })
                }
            }
            onNodeWithText("LINK_DOWN").assertExists()
            onAllNodesWithText("Retry now").assertCountEquals(1)
            onNodeWithText("Retry now").assertTarget(48).performClick()
            assertEquals(HomeEvent.RetryNow(TargetId.CUSTOM), event)
            onNodeWithContentDescription("Close").assertTarget(48).performClick()
            onNodeWithText("NO_POSITION").assertExists()
            onNodeWithText("1 of 3").assertTarget(48).performClick()
            onAllNodesWithText("Retry now").assertCountEquals(3)
            queue = queue.with(banners.take(1))
            onNodeWithText("POINTS_HIDDEN").assertExists()
            onAllNodesWithText("1 of", substring = true).assertCountEquals(0)
            queue = queue.with(banners.take(2))
            onNodeWithText("1 of 2").assertExists()
        }

    /** Its words change every ten seconds, which nobody wants to hear each time. */
    @Test
    fun aScreenReaderTellsABannerOnce() =
        onScreen {
            val told = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)
            var seconds by mutableStateOf(30)
            mainClock.autoAdvance = false
            setContent {
                val silent = Banner(BannerKey(BannerKind.NO_PACKET), Phrase.Verbatim("Nothing for $seconds s"))
                ThingsTheme(isDark = false) { BannerHost(BannerQueue().with(listOf(silent)), {}) }
            }
            mainClock.advanceTimeByFrame()
            onNode(told).assertExists()
            mainClock.advanceTimeBy(3_000)
            seconds = 40
            mainClock.advanceTimeByFrame()
            onNodeWithText("Nothing for 40 s").assertExists()
            onNode(told).assertDoesNotExist()
        }

    /** REQ-F-170, F-171. */
    @Test
    fun aSecretIsHiddenUntilTheEyeIsTapped() =
        onScreen {
            val secret = TextFieldState()
            var isThere by mutableStateOf(true)
            setContent {
                // As in the navigation, which keeps what a screen has saved while another one is open
                val screens = rememberSaveableStateHolder()
                ThingsTheme(isDark = false) {
                    if (isThere) screens.SaveableStateProvider("profile") { SecretField(secret, "API key") }
                }
            }
            onNodeWithText("API key").performTextInput(" NNSXS.exaMple.kEy ")
            assertEquals(" NNSXS.exaMple.kEy ", secret.text.toString())
            assertHidden(true)
            onNodeWithContentDescription("Show").assertTarget(48).performClick()
            assertHidden(false)
            isThere = false
            waitForIdle()
            isThere = true
            assertHidden(true)
        }

    /** Compose tells the system so, which then neither shows nor reads out the text; the pictures show the dots. */
    private fun ComposeUiTest.assertHidden(isHidden: Boolean) {
        val field = onNodeWithText("API key").fetchSemanticsNode().config
        assertEquals(isHidden, field[SemanticsProperties.IsPasswordObfuscated])
        assertTrue(SemanticsProperties.Password in field)
        assertTrue(SemanticsActions.CopyText !in field && SemanticsActions.CutText !in field)
    }
}
