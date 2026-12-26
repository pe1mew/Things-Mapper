// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.android

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The height above sea level on a phone before Android 14 (TC-PO-07). */
class HeightTest {
    private val sentence = "\$GNGGA,101010.00,5205.0000,N,00507.0000,E,1,11,0.8,12.3,M,45.1,M,,*5A\r\n"

    @Test
    fun theSeparationStandsInGga() = assertEquals(45.1, geoidalSeparation(sentence))

    @Test
    fun itMayBeBelowTheEllipsoid() =
        assertEquals(-33.0, geoidalSeparation("\$GPGGA,,3723.2475,N,12158.3416,W,1,07,1.0,9.0,M,-33.0,M,,"))

    @Test
    fun saysNothingWithoutAPosition() {
        assertNull(geoidalSeparation("\$GNGGA,101010.00,,,,,0,00,99.99,,M,45.1,M,,*5A"))
        assertNull(geoidalSeparation("\$GNGGA,101010.00,,,,,,,,,,,,,*5A"))
    }

    @Test
    fun saysNothingWhenItIsNotThere() {
        assertNull(geoidalSeparation(sentence.replace("45.1,M", ",M")))
        assertNull(geoidalSeparation(sentence.replace("45.1,M", "45.1,")))
        assertNull(geoidalSeparation("\$GNGGA,101010.00"))
        assertNull(geoidalSeparation(""))
    }

    @Test
    fun anotherSentenceHasAnotherMeaning() = assertNull(geoidalSeparation(sentence.replace("GGA", "GNS")))
}
