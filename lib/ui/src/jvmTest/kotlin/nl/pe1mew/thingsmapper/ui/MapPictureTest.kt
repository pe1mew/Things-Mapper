// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.Db
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.Fix
import nl.pe1mew.thingsmapper.core.GatewayLocation
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.Reception
import nl.pe1mew.thingsmapper.core.SessionSummary
import nl.pe1mew.thingsmapper.core.StartProblem
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.map.Camera
import nl.pe1mew.thingsmapper.map.MapState
import nl.pe1mew.thingsmapper.map.MapStyle
import nl.pe1mew.thingsmapper.map.TileId
import nl.pe1mew.thingsmapper.map.TileImages
import nl.pe1mew.thingsmapper.map.Viewport
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.examplePosition
import nl.pe1mew.thingsmapper.testing.exampleReception
import nl.pe1mew.thingsmapper.testing.exampleSession
import nl.pe1mew.thingsmapper.testing.exampleTime
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * SCR-02, SCR-20 and SCR-30 as in the pictures of `src/jvmTest/resources/golden`. Without the name of the source and
 * those of the gateways: the map writes them with the letters of the system, which differ from one computer to another.
 */
class MapPictureTest : ScreenPicture() {
    private fun words(text: String) = Phrase.Verbatim(text)

    private val indicators =
        listOf(
            Indicator(IndicatorKind.LINK, words("connected"), Tone.OK, "my-app", words("my-app")),
            Indicator(IndicatorKind.POSITION, words("4 m · 11 sat"), Tone.OK, brief = words("4 m")),
            Indicator(IndicatorKind.PACKET, words("3 s · −97 dBm · 3 GW"), Tone.NEUTRAL, brief = words("−97 dBm")),
            Indicator(IndicatorKind.UPLOAD, words("queue 0"), Tone.OK, brief = words("0")),
        )

    private fun heard(
        gateway: String,
        rssi: Double,
        lat: Double,
        lon: Double,
        snr: Double = 7.5,
    ): Reception =
        exampleReception(gateway).copy(
            rssi = Dbm(rssi),
            snr = Db(snr),
            location = GatewayLocation(lat, lon),
        )

    private fun uplink(
        i: Int,
        receptions: List<Reception>,
    ): Measurement =
        exampleMeasurement("m-$i", receptions = receptions).copy(
            position =
                examplePosition().copy(fixTime = exampleTime(i * 20), lat = 52.0 + i * 0.0015, lon = 5.0 + i * 0.002),
            fCnt = 2720L + i,
            flags = emptySet(),
            pbOnly = false,
        )

    private val levels = listOf(-138.0, -118.0, -113.0, -109.0, -104.0, -97.0)

    private fun session() =
        SessionOnMap().apply {
            levels.forEachIndexed { i, level ->
                add(uplink(i, listOf(heard("", level, 52.012, 4.997), heard(" ", level - 4, 52.002, 5.016))))
            }
        }

    private val last =
        uplink(
            5,
            listOf(
                heard("eui-b827ebfffe123456", -97.0, 52.012, 4.997),
                heard("a-gateway-with-quite-a-long-name-2", -104.0, 52.002, 5.016, 2.25),
                heard("gw-3", -118.0, 52.0, 5.0, -7.0),
            ),
        )

    private val fix =
        Fix(
            exampleTime(100),
            52.0075,
            5.01,
            PositionLabel.NMEA,
            accuracyM = 40.0,
            satellites = 11,
            speed = 13.4,
            bearing = 76.0,
        )

    private val uploads = mapOf(TargetId.TTNMAPPER to mapOf(OutboxState.DONE to 121L, OutboxState.PENDING to 2L))
    private val live =
        LiveView(
            last,
            3.seconds,
            fix,
            1.seconds,
            42.minutes,
            SessionSummary(exampleSession(), 125, 123, 300, uploads),
        )
    private val running =
        HomeState(indicators, Control.STOP, live = live, profile = van, version = "Things Mapper 1.0.0")

    private inner class Case(
        val width: Int,
        val height: Int,
    ) {
        var home = running
        var fontScale = 1f
        var isKiosk = false
        var insets = WindowInsets()
        var hasLegend = true
        var hasLayers = false
    }

    /** The map in the frame that belongs to it. */
    private fun draw(
        name: String,
        width: Int,
        height: Int,
        change: Case.() -> Unit = {},
    ) = with(Case(width, height).apply(change)) {
        val drawn = session()
        var latest: MapState? = null
        val measures = if (isKiosk) Measures.KIOSK else Measures.USUAL
        val isReady = { latest?.isFinished ?: false }
        compare(name, Display(width to height, fontScale, measures), isReady) {
            val isDark = LocalColours.current.isDark
            val map =
                remember {
                    val map = MapState(drawn.scene, Camera.at(52.0, 5.0, 14.0, Viewport(1, 1)))
                    map.position = fix
                    map.also { latest = it }
                }
            val layout = AppLayout.of(width.dp, height.dp, isKiosk)
            AppFrame(FrameState(layout, Screen.MAP, null), {}, insets) { room ->
                val state = MapScreenState(map, plain(isDark), drawn.figures, hasLegend = hasLegend)
                MapScreen(MapParts(home, state, {}, {}, ScreenPlace(layout, room) {}), hasLayers)
            }
        }
    }

    private fun plain(isDark: Boolean) =
        object : TileImages {
            override val style = if (isDark) MapStyle.NIGHT else MapStyle.STANDARD

            override fun image(id: TileId) = null
        }

    @Test
    fun onAPhone() = draw("map-phone", 360, 640) { insets = WindowInsets(top = 24.dp, bottom = 32.dp) }

    @Test
    fun beforeTheStart() =
        draw("map-phone-start", 360, 640) {
            val hidden = BannerQueue().with(listOf(hiddenPointsBanner {}))
            home = HomeState(indicators, Control.START, missing = StartProblem.NO_PROFILE, banners = hidden)
            hasLegend = false
        }

    @Test
    fun theLayersOnAPhone() = draw("map-phone-layers", 360, 640) { hasLayers = true }

    @Test
    fun onAPhoneSideways() = draw("map-phone-sideways", 740, 360) { insets = WindowInsets(left = 32.dp, top = 24.dp) }

    @Test
    fun theLayersOnAPhoneSideways() = draw("map-phone-sideways-layers", 740, 360) { hasLayers = true }

    @Test
    fun withLargeLetters() = draw("map-phone-large-font", 360, 640) { fontScale = 2f }

    @Test
    fun onTheDesktop() = draw("map-desktop", 1024, 640)

    @Test
    fun theLayersOnTheDesktop() = draw("map-desktop-layers", 1024, 640) { hasLayers = true }

    @Test
    fun onTheKiosk() = draw("map-kiosk", 800, 480) { isKiosk = true }

    @Test
    fun theLayersOnTheKiosk() =
        draw("map-kiosk-layers", 800, 480) {
            isKiosk = true
            hasLayers = true
        }
}
