// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** FDS-11: what goes wrong is told in time, and not before. */
class SessionAlertsTest {
    private val MapperBed.alerts get() = app.alerts.state.value

    private fun MapperBed.link() = network.links.last()

    private fun MapperBed.lasts(since: Since?): Duration? = since?.let(app.alerts::lasting)

    private suspend fun MapperBed.map(profile: Profile = this.profile) {
        prepare(profile)
        app.start()
        pass()
    }

    private fun MapperBed.fixNow(accuracyM: Double = 4.0) {
        val now = Fix(app.position.now(), 52.0, 6.0, PositionLabel.NMEA, accuracyM = accuracyM)
        receiver("/dev/one").fixes.tryEmit(now)
        pass()
    }

    private fun MapperBed.hear(result: ParseResult = ParseResult.Parsed(uplink(receptionTime = clock.now()))) {
        link().deliver(network.adapter.message("node-1", result, clock.now()))
        pass()
    }

    private val lost = LinkState.Backoff(LinkError.Transport(TransportProblem.LOST, "lost"))
    private val refused = LinkError.Certificate("lab", "home")

    @Test
    fun aLinkThatIsDownIsToldAfterHalfAMinute() =
        onMapper {
            map()
            pass(60.seconds)
            assertNull(alerts.linkDown)
            link().state.value = lost
            pass(20.seconds)
            // Trying again does not begin the count anew
            link().state.value = LinkState.Connecting
            pass(9.seconds)
            assertNull(alerts.linkDown)
            pass(1.seconds)
            assertEquals(30.seconds, lasts(alerts.linkDown))
            link().state.value = lost
            pass(30.seconds)
            assertEquals(60.seconds, lasts(alerts.linkDown))
            link().state.value = LinkState.Connected
            pass()
            assertNull(alerts.linkDown)
        }

    @Test
    fun aCertificateIsToldAtOnceAndStaysWhileTheLinkTries() =
        onMapper {
            map()
            link().state.value = LinkState.Backoff(refused)
            pass()
            assertEquals(refused, alerts.certificate)
            link().state.value = LinkState.Connecting
            pass()
            assertEquals(refused, alerts.certificate)
            link().state.value = lost
            pass()
            assertNull(alerts.certificate)
            link().state.value = LinkState.Backoff(refused)
            pass()
            link().state.value = LinkState.Connected
            pass()
            assertNull(alerts.certificate)
        }

    @Test
    fun silenceCountsFromTheLastPacketOrTheStart() =
        onMapper {
            map()
            pass(5.minutes - 1.seconds)
            assertNull(alerts.silent)
            pass(1.seconds)
            assertEquals(5.minutes, lasts(alerts.silent))
            hear()
            assertNull(alerts.silent)
            pass(3.minutes)
            hear()
            pass(4.minutes)
            assertNull(alerts.silent)
            pass(1.minutes)
            assertEquals(5.minutes, lasts(alerts.silent))
        }

    @Test
    fun theLastPacketOfAnEarlierSessionIsNoSilence() =
        onMapper {
            map()
            hear()
            app.sessions.stop()
            pass(1.minutes)
            app.start()
            pass(4.minutes + 30.seconds)
            assertNull(alerts.silent)
            pass(30.seconds)
            assertNotNull(alerts.silent)
        }

    @Test
    fun aPositionThatIsGoneCountsFromTheLastFix() =
        onMapper {
            map()
            pass(20.seconds)
            fixNow()
            // It is good for 10 s, and gone for 30 s after 30 s
            pass(29.seconds)
            assertNull(alerts.noPosition)
            pass(2.seconds)
            assertEquals(31, lasts(alerts.noPosition)?.inWholeSeconds)
            fixNow()
            assertNull(alerts.noPosition)
        }

    @Test
    fun aPositionThatNeverCameIsToldToo() =
        onMapper {
            map()
            pass(29.seconds)
            assertNull(alerts.noPosition)
            pass(1.seconds)
            assertEquals(30.seconds, lasts(alerts.noPosition))
        }

    @Test
    fun nodesWithGpsNeedNoPositionOfTheApp() =
        onMapper {
            map(profile.withMode("node-1", NodeMode(PositionMode.NODE, setByUser = true)))
            pass(2.minutes)
            assertNull(alerts.noPosition)
        }

    @Test
    fun tenMessagesInARowThatCannotBeReadAreTold() =
        onMapper {
            map()
            val wrong = ParseResult.Error(ParseError.NOT_JSON, "x")
            repeat(9) { hear(wrong) }
            assertFalse(alerts.isUnreadable)
            hear(wrong)
            assertTrue(alerts.isUnreadable)
            hear()
            assertFalse(alerts.isUnreadable)
        }

    @Test
    fun withoutASessionNothingIsWrong() =
        onMapper {
            prepare()
            app.open()
            pass(10.minutes)
            assertEquals(SessionAlerts(), alerts)
            app.start()
            pass()
            link().state.value = LinkState.Backoff(refused)
            pass(10.minutes)
            repeat(10) { hear(ParseResult.Error(ParseError.NOT_JSON, "x")) }
            assertTrue(with(alerts) { linkDown != null && silent != null && noPosition != null && isUnreadable })
            app.sessions.stop()
            pass()
            assertEquals(SessionAlerts(), alerts)
        }
}
