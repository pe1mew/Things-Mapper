// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.AppSettings
import nl.pe1mew.thingsmapper.core.CueSettings
import nl.pe1mew.thingsmapper.core.EndpointAuth
import nl.pe1mew.thingsmapper.core.EndpointInput
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.HttpHeader
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.PayloadFormat
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionState
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.SourceProblem
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadSettings
import nl.pe1mew.thingsmapper.map.BaseMap
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.map.OwnMap
import nl.pe1mew.thingsmapper.testing.EXAMPLE_START
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.uploads_sent
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

/** SCR-09 as the maintainer approved it. */
class SettingsPictureTest : ScreenPicture() {
    private val usb = "/dev/serial/by-id/usb-u-blox_AG_7_GPS-if00"
    private val receiver = SourceOffer("position-serial", PositionLabel.NMEA, listOf(usb))
    private val fix = Fix(EXAMPLE_START, 51.98512, 5.89873, PositionLabel.NMEA, accuracyM = 4.0, satellites = 11)
    private val facts =
        SettingsFacts(
            profile = "TTN – my-app",
            installation = "3f2b8c1e-5a7d-4e90-b6c4-0d9e7a51f8b2",
            version = "1.0.0",
            targets = setOf(TargetId.TTNMAPPER, TargetId.CUSTOM),
            server = "mapper.example",
            offers = listOf(receiver),
            position = PositionStatus(PositionState.Current(fix), EXAMPLE_START + 1.seconds),
            tiles = 212_000_000,
            usualCache = 1000,
        )
    private val receiving: Map<SettingKey<*>, Any?> =
        mapOf(
            ReceiverSettings.source to receiver.id,
            ReceiverSettings.port to usb,
            UploadSettings.consent to true,
            UploadSettings.customEnabled to true,
        )
    private val everything = AppSettings.showAll to true
    private val phone = 360 to 640

    private class Look(
        val size: Pair<Int, Int>,
        val layout: AppLayout = AppLayout.PHONE,
        val fontScale: Float = 1f,
    )

    private fun draw(
        name: String,
        state: SettingsState,
        look: Look = Look(phone),
    ) = compare(name, look.size, look.fontScale, measuresOf(look.layout)) {
        CompositionLocalProvider(LocalIsPhone provides (look.layout == AppLayout.PHONE)) {
            val bars = if (look.layout == AppLayout.PHONE) WindowInsets(top = 24.dp, bottom = 32.dp) else WindowInsets()
            AppFrame(FrameState(look.layout, Screen.SETTINGS), {}, bars) { room ->
                val sent = phrase(Res.string.uploads_sent, phrase(121))
                SettingsScreen(SettingsParts(state, {}, ScreenPlace(look.layout, room) {}, sent) { 52.0 to 5.0 })
            }
        }
    }

    private fun measuresOf(layout: AppLayout) = if (layout == AppLayout.KIOSK) Measures.KIOSK else Measures.USUAL

    private fun state(
        page: SettingsPage,
        values: Map<SettingKey<*>, Any?> = receiving,
        facts: SettingsFacts = this.facts,
        form: PageForm? = null,
    ) = SettingsState(page, SettingValues(values), facts, form)

    private val overview = state(SettingsPage.OVERVIEW)

    @Test
    fun theOverview() = draw("settings", overview, Look(360 to 720))

    @Test
    fun theOverviewWithLargeLetters() = draw("settings-large-font", overview, Look(360 to 900, fontScale = 2f))

    @Test
    fun theOverviewOnTheKiosk() = draw("settings-kiosk", overview, Look(800 to 480, AppLayout.KIOSK))

    @Test
    fun theOverviewOnTheDesktop() = draw("settings-desktop", overview, Look(1024 to 720, AppLayout.DESKTOP))

    private fun mapping(
        values: Map<SettingKey<*>, Any?>,
        facts: SettingsFacts = this.facts,
        change: MappingForm.() -> Unit = {},
    ) = state(SettingsPage.MAPPING, values, facts, MappingForm(SettingValues(values)).apply(change))

    @Test
    fun mapping() = draw("settings-mapping", mapping(receiving), Look(360 to 760))

    @Test
    fun allOfMapping() {
        val values = receiving + everything + (MappingSettings.isExperiment to true)
        draw("settings-mapping-all", mapping(values), Look(360 to 1240))
    }

    @Test
    fun mappingOnTheKiosk() = draw("settings-mapping-kiosk", mapping(receiving), Look(800 to 480, AppLayout.KIOSK))

    @Test
    fun aFixedPosition() {
        val noSource =
            facts.copy(
                position = PositionStatus(PositionState.NoSource(SourceProblem.NOT_CHOSEN), EXAMPLE_START),
            )
        val state =
            mapping(emptyMap(), noSource) {
                isPlacing = true
                moveTo(51.98512, 5.89873)
            }
        draw("settings-fixed-position", state, Look(360 to 860))
    }

    /** Only a phone has it (WP-2.12). */
    private val ofAPhone = facts.copy(canSound = true, canVibrate = true)

    @Test
    fun theOverviewOfAPhone() {
        val values = receiving + (CueSettings.sound to true)
        draw("settings-phone", state(SettingsPage.OVERVIEW, values, ofAPhone), Look(360 to 780))
    }

    @Test
    fun alertsAndSounds() {
        val values = receiving + (CueSettings.sound to true)
        draw("settings-alerts", state(SettingsPage.ALERTS, values, ofAPhone), Look(360 to 480))
    }

    /** The variant with Google Play services (TDS-9.5). */
    @Test
    fun aPhoneWithPlayServices() {
        val offers = listOf(PositionLabel.GPS, PositionLabel.FUSED).map { SourceOffer(it.label, it, emptyList()) }
        val here =
            PositionStatus(
                PositionState.Current(fix.copy(source = PositionLabel.FUSED, satellites = null)),
                EXAMPLE_START,
            )
        val values = receiving + (ReceiverSettings.source to PositionLabel.FUSED.label)
        draw("settings-play-services", mapping(values, facts.copy(offers = offers, position = here)))
    }

    @Test
    fun aPhoneWhoseReceiverSearches() {
        val offer = SourceOffer("gps", PositionLabel.GPS, canApproximate = true)
        val nothing = PositionStatus(PositionState.Searching, EXAMPLE_START)
        val values =
            receiving + mapOf(ReceiverSettings.source to "gps", ReceiverSettings.approximate to true)
        draw("settings-approximate", mapping(values, facts.copy(offers = listOf(offer), position = nothing)))
    }

    @Test
    fun noReceiver() {
        val nothing = PositionStatus(PositionState.NoSource(SourceProblem.NOT_CONNECTED), EXAMPLE_START)
        val values = receiving + (ReceiverSettings.port to "")
        draw(
            "settings-no-receiver",
            mapping(values, facts.copy(offers = listOf(receiver.copy(ports = emptyList())), position = nothing)),
        )
    }

    @Test
    fun theMap() = draw("settings-map", state(SettingsPage.MAP), Look(360 to 860))

    @Test
    fun aMapOfTheUser() {
        val own =
            OwnMap(Secret("https://{s}.maps.example/{z}/{x}/{y}.png"), "© Example maps", 0..19, listOf("a", "b", "c"))
        draw("settings-own-map", state(SettingsPage.OWN_MAP, form = OwnMapForm(own)), Look(360 to 860))
    }

    @Test
    fun aMapThatIsNotRight() {
        val form = OwnMapForm(null)
        form.address.fill("https://maps.example/{z}/{x}.png")
        val values = receiving + (MapSettings.baseMap to BaseMap.STANDARD)
        draw("settings-own-map-wrong", state(SettingsPage.OWN_MAP, values, form = form), Look(360 to 760))
    }

    @Test
    fun theUploads() = draw("settings-upload", state(SettingsPage.UPLOAD), Look(360 to 760))

    @Test
    fun myServer() {
        val input = EndpointInput(Secret("https://mapper.example/hook"), EndpointAuth.BEARER, Secret("t0ken"))
        val form = ServerForm(input, PayloadFormat.INGRESS_V4)
        draw("settings-server", state(SettingsPage.MY_SERVER, form = form), Look(360 to 860))
    }

    @Test
    fun allOfMyServer() {
        val header = HttpHeader("X-Experiment", Secret("{experiment}"))
        val input = EndpointInput(Secret("https://mapper.example/hook"), headers = listOf(header))
        val form = ServerForm(input, PayloadFormat.TTS_UPLINK)
        val values = receiving + everything + (UploadSettings.sendFailingCheck to true)
        draw("settings-server-all", state(SettingsPage.MY_SERVER, values, form = form), Look(360 to 1240))
    }

    @Test
    fun theDisplay() = draw("settings-display", state(SettingsPage.DISPLAY))

    @Test
    fun aQuestion() {
        val question = SettingsQuestion(SettingsQuestion.Kind.SWITCH_OFF, 14) {}
        draw("settings-question", state(SettingsPage.UPLOAD).copy(question = question))
    }

    @Test
    fun theWarning() {
        val question = SettingsQuestion(SettingsQuestion.Kind.SEND_FAILING) {}
        draw(
            "settings-failing",
            state(
                SettingsPage.MY_SERVER,
                form = ServerForm(EndpointInput(Secret("")), PayloadFormat.INGRESS_V4),
            ).copy(question = question),
        )
    }

    /** What the owner of the computer has set. */
    @Test
    fun ofTheFile() {
        val fixed = setOf(ReceiverSettings.source, MappingSettings.freshnessWindow)
        val values = SettingValues(receiving, fixed)
        draw("settings-file", SettingsState(SettingsPage.MAPPING, values, facts, MappingForm(values)), Look(360 to 760))
    }
}
