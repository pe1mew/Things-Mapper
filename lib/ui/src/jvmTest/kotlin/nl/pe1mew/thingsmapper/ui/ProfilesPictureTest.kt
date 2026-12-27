// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.flowOf
import nl.pe1mew.thingsmapper.core.ConnectionTestState
import nl.pe1mew.thingsmapper.core.HeardNode
import nl.pe1mew.thingsmapper.core.KeyAnswer
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.LinkState
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.NodeMode
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.ProfileReading
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.TransportProblem
import nl.pe1mew.thingsmapper.format.chirpstack.chirpStackV4Fields
import nl.pe1mew.thingsmapper.format.tts.ttsV3Fields
import kotlin.test.Test

/** SCR-07 and SCR-08 as in the pictures of `src/jvmTest/resources/golden`. */
class ProfilesPictureTest : ScreenPicture() {
    private val host = "eu1.cloud.thethings.network"
    private val mine =
        van.copy(
            name = "TTN – my-app",
            host = host,
            applicationId = "my-app",
            tenantId = "ttn",
            deviceIds = listOf("mapper-01", "tracker-7"),
            positionModes = mapOf("tracker-7" to NodeMode(PositionMode.NODE, setByUser = false)),
        )
    private val lab =
        Profile(
            ProfileId("p2"),
            "Lab ChirpStack",
            NetworkServerType.CHIRPSTACK_V4,
            "chirpstack.lab.example",
            8883,
            applicationId = "11111111-2222-3333-4444-555555555555",
            contribute = false,
        )
    private val authority = "CN=Lab authority,O=Example"
    private val rows =
        listOf(
            ProfileRow(mine, isActive = true),
            ProfileRow(lab),
            ProfileRow(mine.copy(id = ProfileId.ofFile("Bench"), name = "Bench", tls = false, allNodes = true)),
            ProfileRow(mine.copy(id = ProfileId("p4"), name = "TTN – my-app (copy)"), lacksKey = true),
        )
    private val key = Secret("NNSXS." + "A".repeat(39) + "." + "B".repeat(52))
    private val bars = WindowInsets(top = 24.dp, bottom = 32.dp)
    private val phone = 360 to 640

    private fun list(
        name: String,
        state: ProfilesState,
        size: Pair<Int, Int> = phone,
        layout: AppLayout = AppLayout.PHONE,
        fontScale: Float = 1f,
    ) = compare(name, size, fontScale, if (layout == AppLayout.KIOSK) Measures.KIOSK else Measures.USUAL) {
        AppFrame(FrameState(layout, Screen.PROFILES), {}, WindowInsets()) { room ->
            ProfileList(state, {}, ScreenPlace(layout, room) {})
        }
    }

    @Test
    fun theList() = list("profiles", ProfilesState(rows, hasFiles = true))

    @Test
    fun theListWithLargeLetters() = list("profiles-large-font", ProfilesState(rows, hasFiles = true), fontScale = 2f)

    @Test
    fun withoutProfiles() = list("profiles-empty", ProfilesState(emptyList(), hasFiles = true))

    @Test
    fun theListOnTheKiosk() = list("profiles-kiosk", ProfilesState(rows), 800 to 480, AppLayout.KIOSK)

    @Test
    fun theListOnTheDesktop() =
        list("profiles-desktop", ProfilesState(rows, hasFiles = true), 1024 to 720, AppLayout.DESKTOP)

    @Test
    fun aQuestion() =
        list("profiles-question", ProfilesState(rows, question = ProfileQuestion.Delete(mine)), 360 to 400)

    @Composable
    private fun OnPhone(content: @Composable (PaddingValues) -> Unit) =
        CompositionLocalProvider(LocalIsPhone provides true) {
            AppFrame(FrameState(AppLayout.PHONE, Screen.PROFILES), {}, bars, content = content)
        }

    private fun form(
        name: String,
        parts: EditorParts,
        size: Pair<Int, Int> = 360 to 1040,
        fontScale: Float = 1f,
        measures: Measures = Measures.USUAL,
    ) = compare(name, size, fontScale, measures) {
        OnPhone { room -> EditorPage(parts, room) }
    }

    private fun parts(
        form: ProfileForm,
        key: KeyStatus? = null,
        types: List<NetworkServerType> = emptyList(),
        look: FormLook = FormLook(),
    ) = EditorParts(form, types, key, look) {}

    private val both = listOf(NetworkServerType.TTS_V3, NetworkServerType.CHIRPSTACK_V4)
    private val application =
        KeyAnswer.Application(
            mapOf(ProfileField.APPLICATION_ID to "my-app"),
            canReadUplinks = true,
        )

    @Test
    fun aPastedKey() = form("editor", parts(ProfileForm(ttsV3Fields, mine, key), KeyStatus.Answered(host, application)))

    @Test
    fun aNewProfile() {
        val new = mine.copy(name = "", applicationId = "", deviceIds = emptyList())
        form("editor-new", parts(ProfileForm(ttsV3Fields, new), types = both))
    }

    @Test
    fun aKeyThatIsUnknown() {
        val form = ProfileForm(ttsV3Fields, mine.copy(applicationId = "", deviceIds = emptyList()), key)
        form("editor-unknown-key", parts(form, KeyStatus.Answered(host, KeyAnswer.Unknown), both), phone)
    }

    @Test
    fun aServerOfOnesOwn() {
        val open = lab.copy(tls = false, port = 1883, insecureAcknowledged = true, caCertificate = "PEM")
        val topic = "application/${lab.applicationId}/device/+/event/up"
        val look =
            FormLook(
                showsAll = true,
                hasCustom = true,
                topics = listOf(topic),
                authority = AuthorityState(true, listOf(authority)),
            )
        form("editor-chirpstack", parts(ProfileForm(chirpStackV4Fields, open), look = look), 360 to 1560)
    }

    @Test
    fun theFormWithLargeLetters() =
        form("editor-large-font", parts(ProfileForm(ttsV3Fields, mine, key), KeyStatus.Asking(host)), fontScale = 2f)

    @Test
    fun theFormOnTheKiosk() =
        compare("editor-kiosk", 800 to 480, measures = Measures.KIOSK) {
            AppFrame(FrameState(AppLayout.KIOSK, Screen.PROFILES), {}, WindowInsets()) { room ->
                EditorPage(parts(ProfileForm(ttsV3Fields, mine, key)), room)
            }
        }

    private val heard =
        listOf(
            HeardNode("mapper-01", 2, setOf("a", "b", "c"), NodePosition.Missing(NoPositionReason.NO_FIELDS)),
            HeardNode("tracker-7", 1, setOf("a"), NodePosition.Found(52.0, 5.0, satellites = 9)),
            HeardNode("parking-bay-2", 4, setOf("a", "b"), NodePosition.Missing(NoPositionReason.NOT_DECODED)),
        )

    private fun search(
        name: String,
        state: ConnectionTestState,
    ) = compare(name, 360 to 760) {
        val search = NodeSearch(mine, "my-app@ttn") { flowOf(state) }
        OnPhone { room -> SearchPage(search, ProfileForm(ttsV3Fields, mine), room, {}, {}) }
    }

    @Test
    fun theNodesHeard() = search("search", ConnectionTestState(LinkState.Connected, nodes = heard))

    @Test
    fun aTestThatFailed() {
        val refused = LinkError.Transport(TransportProblem.UNREACHABLE, "")
        search("search-failed", ConnectionTestState(LinkState.Disconnected, refused))
    }

    @Test
    fun whosePosition() =
        compare("position-sheet", phone) {
            CompositionLocalProvider(LocalIsPhone provides true) {
                PositionSheet("tracker-7", NodeMode(PositionMode.NODE, setByUser = false), heard[1].position, {}, {})
            }
        }

    @Test
    fun theHelpOnTheDesktop() = compare("help-sheet", 800 to 560) { HelpSheet {} }

    private fun transfer(
        name: String,
        step: TransferStep,
        size: Pair<Int, Int> = phone,
        isPhone: Boolean = true,
        measures: Measures = Measures.USUAL,
    ) = compare(name, size, measures = measures) {
        CompositionLocalProvider(LocalIsPhone provides isPhone) { TransferSheets(step) {} }
    }

    private val code = CodePicture(qrCode("""{"thingsmapper_profile":1,"name":"${"x".repeat(400)}"}"""))

    @Test
    fun anExport() =
        transfer(
            "export",
            TransferStep.Export(mine, KeyChoice(exists = true), FileWays(canShare = true)),
            360 to 420,
        )

    @Test
    fun theWarningBeforeTheKey() =
        transfer("export-question", TransferStep.Export(mine, KeyChoice(exists = true, isAsked = true)), 360 to 420)

    @Test
    fun aCodeWithTheKey() = transfer("code", TransferStep.Code(mine, KeyChoice(exists = true, isIncluded = true), code))

    @Test
    fun theCodeOnTheKiosk() {
        val step = TransferStep.Code(mine, KeyChoice(exists = true), code)
        transfer("code-kiosk", step, 800 to 480, isPhone = false, Measures.KIOSK)
    }

    @Test
    fun anImport() =
        transfer(
            "import",
            TransferStep.Import(ProfileReading.Found(mine, key), Phrase.Verbatim("van.json")),
            360 to 760,
        )

    @Test
    fun anImportOnTheDesktop() {
        val open = lab.copy(tls = false, caCertificate = "PEM", networkName = "lab", topicPrefix = "eu868")
        val found = ProfileReading.Found(open, null)
        transfer(
            "import-desktop",
            TransferStep.Import(found, Phrase.Verbatim("lab.json"), listOf(authority), needsKey = false),
            800 to 560,
            isPhone = false,
        )
    }

    @Test
    fun aFileThatIsNoProfile() =
        transfer("import-refused", TransferStep.Refused(ProfileReading.NoProfile, "holiday.jpg"), 360 to 420)
}
