// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.first
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.examplePosition
import nl.pe1mew.thingsmapper.testing.exampleSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Which place counts for the sun (FDS-12.3). It is 14:13 UTC in the tests, so day at 0° and night at 150° east. */
class SunOfMapperTest {
    private suspend fun MapperBed.isDark() = sunThemeOf(app).isDark.first()

    private suspend fun MapperBed.mapped(
        id: String,
        lon: Double,
        seconds: Int,
        session: String = "session-1",
    ) {
        val measurement =
            exampleMeasurement(id, session = session, position = examplePosition().copy(lat = 0.0, lon = lon))
        stores.measurements.storeUplink(
            StoredUplink(measurement.copy(receivedAt = at(seconds)), emptyList(), emptyList()),
        )
    }

    private fun MapperBed.drive(
        seconds: Double,
        lon: Double,
    ) {
        receiver("/dev/one").fixes.tryEmit(fix(seconds).copy(lat = 0.0, lon = lon))
        pass()
    }

    @Test
    fun withoutAnyPlaceItStaysLight() = onMapper { assertEquals(false, isDark()) }

    @Test
    fun theNewestMeasurementCountsBeforeThereIsAFix() =
        onMapper {
            stores.sessions.start(exampleSession())
            mapped("m-1", lon = 150.0, seconds = 1)
            assertEquals(true, isDark())
            mapped("m-2", lon = 0.0, seconds = 2)
            assertEquals(false, isDark())
        }

    @Test
    fun theFixCountsAlsoAnOldOneAndTheSunIsFollowed() =
        onMapper {
            prepare()
            stores.sessions.start(exampleSession())
            mapped("m-1", lon = 0.0, seconds = 1)
            later { app.position.fixes.collect {} }
            drive(0.0, lon = 150.0)
            assertEquals(true, isDark())
            pass(5.minutes)
            assertEquals("Stale", app.position.state.value::class.simpleName)
            assertEquals(true, isDark())
        }

    /** A node that sends its own position needs no receiver. */
    @Test
    fun theLastPacketCountsAboveWhatWasStoredBefore() =
        onMapper {
            prepare(profile.withMode("node-1", NodeMode(PositionMode.NODE, setByUser = true)))
            stores.sessions.start(exampleSession("old"))
            mapped("m-0", lon = 0.0, seconds = -9, session = "old")
            val theme = sunThemeOf(app)
            assertEquals(false, theme.isDark.first())
            app.start()
            pass(1.seconds)
            val position = NodePosition.Found(0.0, 150.0)
            val message = ParseResult.Parsed(uplink(nodePosition = position, receptionTime = at(1)))
            network.links.single().deliver(network.adapter.message("node-1", message, clock.now()))
            pass()
            assertEquals(true, theme.isDark.first())
        }
}
