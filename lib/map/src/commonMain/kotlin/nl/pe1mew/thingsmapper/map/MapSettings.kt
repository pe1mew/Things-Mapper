// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.SettingKey
import kotlin.math.pow
import kotlin.math.roundToLong

/** The settings of the group *Map* (FDS-12.2), and what the map showed last (REQ-F-067). */
public object MapSettings {
    public val baseMap: SettingKey<BaseMap> =
        SettingKey.choice("map.baseMap", DetailLevel.BASIC, BaseMap.STANDARD, BaseMap.entries)
    public val points: SettingKey<Boolean> = SettingKey.flag("map.points", DetailLevel.BASIC, default = true)
    public val lines: SettingKey<Boolean> = SettingKey.flag("map.lines", DetailLevel.BASIC, default = true)
    public val gateways: SettingKey<Boolean> = SettingKey.flag("map.gateways", DetailLevel.BASIC, default = true)
    public val track: SettingKey<Boolean> = SettingKey.flag("map.track", DetailLevel.BASIC, default = true)
    public val legend: SettingKey<Boolean> = SettingKey.flag("map.legend", DetailLevel.BASIC, default = true)

    /** *Follow rotation*: the direction of travel up while the map follows, on a phone and in a car (REQ-F-200). */
    public val turns: SettingKey<Boolean> = SettingKey.flag("map.followRotation", DetailLevel.BASIC, default = false)

    /** The map of the user's own choice as [OwnMapStore] writes it, without its address; empty while there is none. */
    public val own: SettingKey<String> = SettingKey.text("map.own", DetailLevel.ALL, default = "")

    /** The room for tiles on the disk in MB; 0 stands for the usual size, which depends on the kind of computer. */
    public val cacheSize: SettingKey<Int> = SettingKey.number("map.cacheMb", DetailLevel.ALL, default = 0)

    /** Centre and zoom as [viewText] writes them; empty until the map had a place. No choice of the user. */
    public val view: SettingKey<String> = SettingKey.text("map.view", DetailLevel.BASIC, default = "")

    private const val PLACE_DECIMALS = 5
    private const val ZOOM_DECIMALS = 2
    private const val PARTS = 3
    private val nowhere = Viewport(1, 1)

    /** Such as `52.12345,5.5,14.25`: in one text, so that the three are always of the same moment. */
    public fun viewText(camera: Camera): String =
        listOf(
            WebMercator.lat(camera.y).rounded(PLACE_DECIMALS),
            WebMercator.lon(camera.x).rounded(PLACE_DECIMALS),
            camera.zoom.rounded(ZOOM_DECIMALS),
        ).joinToString(",")

    /** Null when the [text] is no view. */
    public fun camera(text: String): Camera? {
        val parts = text.split(',')
        val numbers = parts.mapNotNull { it.toDoubleOrNull()?.takeIf(Double::isFinite) }
        if (parts.size != PARTS || numbers.size != PARTS) return null
        val (lat, lon, zoom) = numbers
        return Camera.at(lat, lon, zoom.coerceIn(Camera.MIN_ZOOM, Camera.MAX_ZOOM), nowhere)
    }

    private fun Double.rounded(decimals: Int): Double {
        val parts = 10.0.pow(decimals)
        return (this * parts).roundToLong() / parts
    }
}
