// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import nl.pe1mew.thingsmapper.core.ConnectionTestState
import nl.pe1mew.thingsmapper.core.HeardNode
import nl.pe1mew.thingsmapper.core.KeyAnswer
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.OnboardingStep
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.ProfileReading
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.TransportProblem
import nl.pe1mew.thingsmapper.format.chirpstack.chirpStackV4Fields
import nl.pe1mew.thingsmapper.format.tts.ttsV3Fields
import kotlin.test.Test

/** SCR-01, as the maintainer approved it. */
class OnboardingPictureTest : ScreenPicture() {
    private val host = "eu1.cloud.thethings.network"
    private val mine =
        van.copy(
            name = "my-app",
            host = host,
            applicationId = "my-app",
            tenantId = "ttn",
            deviceIds = emptyList(),
        )
    private val lab =
        Profile(
            ProfileId("p2"),
            "",
            NetworkServerType.CHIRPSTACK_V4,
            "chirpstack.lab.example",
            8883,
            applicationId = "11111111-2222-3333-4444-555555555555",
        )
    private val networks = listOf(NetworkServerType.TTS_V3, NetworkServerType.CHIRPSTACK_V4)
    private val phone = 360 to 740
    private val desk = 1000 to 760

    private fun parts(
        step: OnboardingStep,
        settings: SettingsState = SettingsState(),
        contributes: Boolean = false,
    ) = OnboardingParts(
        OnboardingState(step, null, contributes, networks, canImport = true),
        {},
        SettingsParts(settings, {}, ScreenPlace(AppLayout.PHONE, PaddingValues()) {}),
    )

    private fun draw(
        name: String,
        size: Pair<Int, Int> = phone,
        fontScale: Float = 1f,
        page: @Composable () -> Unit,
    ) = compare("onboarding-$name", size, fontScale) {
        CompositionLocalProvider(LocalIsPhone provides (size != desk), content = page)
    }

    private fun step(
        name: String,
        parts: OnboardingParts,
        size: Pair<Int, Int> = phone,
        fontScale: Float = 1f,
    ) = draw(name, size, fontScale) { OnboardingStepPage(parts, {}, null) }

    @Test
    fun welcome() = step("welcome", parts(OnboardingStep.WELCOME))

    @Test
    fun welcomeWithLargeLetters() =
        step("welcome-large-font", parts(OnboardingStep.WELCOME), 360 to 1200, fontScale = 2f)

    @Test
    fun welcomeOnItsSide() = step("welcome-landscape", parts(OnboardingStep.WELCOME), 740 to 360)

    @Test
    fun yourData() = step("data", parts(OnboardingStep.YOUR_DATA))

    @Test
    fun theNetworks() = step("network", parts(OnboardingStep.NETWORK))

    @Test
    fun theSourceOnAComputer() {
        val values = SettingValues(mapOf(ReceiverSettings.source to "gnss", ReceiverSettings.port to "/dev/ttyACM0"))
        val offers = listOf(SourceOffer("gnss", PositionLabel.NMEA, listOf("/dev/ttyACM0")))
        val state = SettingsState(SettingsPage.MAPPING, values, SettingsFacts(offers = offers), MappingForm(values))
        step("source", parts(OnboardingStep.RIGHTS, state), desk)
    }

    private fun editor(
        form: ProfileForm,
        key: KeyStatus? = null,
    ) = EditorParts(form, emptyList(), key, FormLook()) {}

    @Test
    fun theKey() =
        draw("key") {
            KeyPage(
                editor(ProfileForm(ttsV3Fields, mine.copy(applicationId = ""))),
                false,
                parts(OnboardingStep.SERVER),
            )
        }

    @Test
    fun aKeyThatIsUnknown() =
        draw("key-unknown", 360 to 1100) {
            val key = Secret("NNSXS." + "A".repeat(39) + "." + "B".repeat(52))
            val form = ProfileForm(ttsV3Fields, mine.copy(applicationId = ""), key)
            val answer = KeyStatus.Answered(host, KeyAnswer.Unknown)
            KeyPage(editor(form, answer), false, parts(OnboardingStep.SERVER))
        }

    @Test
    fun aServerOfOnesOwn() =
        draw("login", 360 to 1000) {
            val parts = parts(OnboardingStep.SERVER, contributes = true)
            LoginPage(editor(ProfileForm(chirpStackV4Fields, lab)), null, parts) {}
        }

    private fun listen(
        name: String,
        state: ConnectionTestState,
        listened: Int,
        chosen: Int = 0,
    ) = draw(name) {
        val search = remember { NodeSearch(mine, null, listened) { flowOf(state) } }
        LaunchedEffect(Unit) {
            search.run()
            search.heard.take(chosen).forEach(search::toggle)
        }
        ListenPage(search, ProfileForm(ttsV3Fields, mine), parts(OnboardingStep.LISTEN))
    }

    private val heard =
        listOf(
            HeardNode("mapper-01", 2, setOf("a", "b", "c"), NodePosition.Missing(NoPositionReason.NO_FIELDS)),
            HeardNode("parking-7", 1, setOf("a"), NodePosition.Missing(NoPositionReason.NO_FIELDS)),
        )

    @Test
    fun oneIsChosen() = listen("listen", ConnectionTestState(LinkState.Connected, nodes = heard), 23, chosen = 1)

    @Test
    fun noneIsChosen() = listen("listen-others", ConnectionTestState(LinkState.Connected, nodes = heard), 48)

    @Test
    fun nothingWasHeard() = listen("listen-quiet", ConnectionTestState(LinkState.Connected, nothingHeardYet = true), 72)

    @Test
    fun theConnectionFailed() {
        val lost = LinkError.Transport(TransportProblem.UNREACHABLE, "")
        listen("listen-failed", ConnectionTestState(LinkState.Disconnected, lost), 0)
    }

    @Test
    fun thePermissions() =
        draw("rights") {
            RightsPage(RightsState(RightsNeed.LOCATION, LocationRight.OPEN, asksNotifications = true), {}) {}
        }

    @Test
    fun readyToMap() =
        draw("ready", 360 to 160) {
            Box(Modifier.padding(12.dp)) { ReadyCard(mine.copy(deviceIds = listOf("mapper-01"))) {} }
        }

    /** The camera sees nothing here. */
    private class Lens(
        isAllowed: Boolean,
    ) : CodeCamera {
        override val isAllowed = MutableStateFlow(isAllowed)

        override suspend fun ask() = Unit

        override fun openAppSettings() = Unit

        @Composable
        override fun Picture(
            modifier: Modifier,
            onCode: (String) -> Unit,
        ) = Box(modifier.background(Color.DarkGray))
    }

    @Test
    fun scanning() =
        draw("scan") { TransferSheets(TransferStep.Scan(ProfileReading.NoProfile), Lens(isAllowed = true)) {} }

    @Test
    fun withoutTheCamera() = draw("scan-refused") { TransferSheets(TransferStep.Scan(), Lens(isAllowed = false)) {} }

    @Test
    fun aCodeOrAFile() = draw("import-choice", 360 to 420) { TransferSheets(TransferStep.Choose) {} }
}
