// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.map

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** REQ-F-067. */
class MapSettingsTest {
    @Test
    fun theViewComesBackAsItWas() {
        val camera = Camera.at(52.123456, -5.5, 14.256, Viewport(400, 300))
        val text = MapSettings.viewText(camera)
        assertEquals("52.12346,-5.5,14.26", text)
        val back = assertNotNull(MapSettings.camera(text))
        assertEquals(52.12346, WebMercator.lat(back.y), absoluteTolerance = 1e-9)
        assertEquals(-5.5, WebMercator.lon(back.x), absoluteTolerance = 1e-9)
        assertEquals(14.26, back.zoom)
    }

    @Test
    fun whatIsNoViewIsNone() {
        for (text in listOf("", "52.0,5.0", "52.0,5.0,x", "52.0,5.0,13,1", "52.0,x,5.0,13", "NaN,5.0,13")) {
            assertNull(MapSettings.camera(text), text)
        }
        assertEquals(Camera.MAX_ZOOM, MapSettings.camera("52,5,99")?.zoom)
    }
}
