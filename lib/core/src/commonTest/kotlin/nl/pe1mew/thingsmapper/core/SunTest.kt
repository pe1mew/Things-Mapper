// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.testing.MemorySettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** FDS-12.3. The times of sunrise and sunset are those of sunrise-sunset.org, read 2026-12-24. */
class SunTest {
    private fun at(text: String) = checkNotNull(Rfc3339.parse(text))

    /** Two minutes before [change] it is as it was, two minutes after it no longer. */
    private fun assertChanges(
        lat: Double,
        lon: Double,
        change: String,
        toNight: Boolean,
    ) {
        assertEquals(!toNight, isNight(lat, lon, at(change) + (-2).minutes), "before $change")
        assertEquals(toNight, isNight(lat, lon, at(change) + 2.minutes), "after $change")
    }

    @Test
    fun nightBeginsAtSunsetAndEndsAtSunrise() {
        assertChanges(52.1, 5.18, "2026-06-21T03:18:27Z", toNight = false)
        assertChanges(52.1, 5.18, "2026-06-21T20:03:45Z", toNight = true)
        assertChanges(52.1, 5.18, "2026-12-21T07:45:27Z", toNight = false)
        assertChanges(52.1, 5.18, "2026-12-21T15:29:13Z", toNight = true)
        assertChanges(-33.87, 151.21, "2026-12-20T18:40:39Z", toNight = false)
        assertChanges(-33.87, 151.21, "2026-12-21T09:05:22Z", toNight = true)
        assertChanges(0.0, 0.0, "2026-03-20T18:10:51Z", toNight = true)
    }

    @Test
    fun farNorthTheSunStaysUpInSummerAndDownInWinter() {
        for (hour in 0..23) {
            val time = hour.toString().padStart(2, '0') + ":00:00Z"
            assertFalse(isNight(69.65, 18.96, at("2026-06-21T$time")), "summer, $time")
            assertTrue(isNight(78.22, 15.65, at("2026-12-21T$time")), "winter, $time")
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun theKioskChangesItsThemeAtSunsetAndRemembersIt() =
        runTest {
            val settings = MemorySettings()
            var time = at("2026-06-21T20:00:00Z")
            val theme = SunTheme(settings, { Place(52.1, 5.18) }) { time.also { time += 1.minutes } }
            assertEquals(listOf(false, true), theme.isDark.take(2).toList())
            assertEquals(4, testScheduler.currentTime.minutesPassed())
            assertTrue(settings.observe(DisplaySettings.wasNight).value)
        }

    @Test
    fun withoutPlaceOrTimeTheThemeStaysAsItWas() =
        runTest {
            val settings = MemorySettings()
            val noon = at("2026-06-21T12:00:00Z")
            for (wasNight in listOf(false, true)) {
                settings.set(DisplaySettings.wasNight, wasNight)
                val noPlace = SunTheme(settings, { null }) { noon }
                val noTime = SunTheme(settings, { Place(52.1, 5.18) }) { null }
                assertEquals(listOf(wasNight), noPlace.isDark.take(1).toList())
                assertEquals(listOf(wasNight), noTime.isDark.take(1).toList())
            }
        }

    private fun Long.minutesPassed() = this / 60_000
}
