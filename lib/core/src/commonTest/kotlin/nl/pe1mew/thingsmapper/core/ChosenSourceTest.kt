// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import nl.pe1mew.thingsmapper.testing.ScriptedReceivers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class ChosenSourceTest {
    /** The map shows the own position. */
    private fun MapperBed.look() = later { app.position.fixes.collect {} }

    @Test
    fun anotherPortTakesOverWhileItRuns() =
        onMapper {
            useReceiver("/dev/one")
            look()
            assertEquals(1, receiver("/dev/one").starts)
            useReceiver("/dev/two")
            pass(1.seconds)
            assertEquals(SourceStatus.Stopped, receiver("/dev/one").status.value)
            assertEquals(SourceStatus.Running, receiver("/dev/two").status.value)
            receiver("/dev/two").fixes.tryEmit(fix(1.0))
            pass()
            assertIs<PositionState.Current>(app.position.state.value)
        }

    @Test
    fun theSpeedOfThePortIsPartOfTheChoice() =
        onMapper {
            useReceiver("/dev/one")
            look()
            stored.set(ReceiverSettings.baud, 38_400)
            pass(1.seconds)
            assertEquals(
                setOf(9600, 38_400),
                receivers.sources.keys
                    .mapNotNull { it?.baud }
                    .toSet(),
            )
        }

    @Test
    fun saysThatNothingIsChosenAndStartsWithTheChoice() =
        onMapper {
            look()
            assertEquals(PositionState.NoSource(SourceProblem.NOT_CHOSEN), app.position.state.value)
            useReceiver("/dev/one")
            pass(1.seconds)
            assertEquals(PositionState.Searching, app.position.state.value)
        }

    @Test
    fun aSettingThatHasNothingToDoWithItLeavesItAlone() =
        onMapper {
            useReceiver("/dev/one")
            look()
            stored.set(ReceiverSettings.altitude, 12.0)
            stored.set(AppSettings.showAll, true)
            pass(1.seconds)
            assertEquals(1, receiver("/dev/one").starts)
        }

    /** The two numbers are stored one after the other: between them the place is one where nobody is. */
    @Test
    fun aFixedPositionIsNeverHalfTheOldOne() =
        onMapper {
            stored.set(ReceiverSettings.source, ReceiverSettings.MANUAL)
            stored.set(ReceiverSettings.latitude, 52.0)
            stored.set(ReceiverSettings.longitude, 5.0)
            val seen = mutableListOf<Fix>()
            later { app.position.fixes.collect { seen += it } }
            pass(3.seconds)
            stored.set(ReceiverSettings.latitude, 40.0)
            pass(100.milliseconds)
            stored.set(ReceiverSettings.longitude, -3.0)
            pass(3.seconds)
            assertEquals(listOf(52.0 to 5.0, 40.0 to -3.0), seen.map { it.lat to it.lon }.distinct())
        }

    @Test
    fun tellsWhatIsWrongWithTheReceiver() =
        onMapper {
            useReceiver("/dev/one")
            look()
            receiver("/dev/one").status.value = SourceStatus.Unavailable(SourceProblem.IN_USE)
            pass()
            assertEquals(PositionState.NoSource(SourceProblem.IN_USE), app.position.state.value)
        }

    @Test
    fun aPositionThatIsNoPlaceOnEarthIsNoChoice() {
        assertFalse(FixedPosition.isValid(90.1, 0.0))
        assertFalse(FixedPosition.isValid(0.0, -180.1))
        assertFalse(FixedPosition.isValid(Double.NaN, 0.0))
    }

    /** A phone: there is nothing to choose (FDS-4.1). */
    @Test
    fun theReceiverOfAPhoneIsChosenByItself() =
        onMapper {
            val own = ScriptedReceivers(hasPorts = false)
            modules = listOf(network, own, FakeUploadModule())
            app.open()
            look()
            assertEquals("position-fake", stored.observe(ReceiverSettings.source).value)
            assertEquals(
                SourceStatus.Running,
                own.sources
                    .getValue(null)
                    .status.value,
            )
        }

    @Test
    fun aFixedPositionStaysTheChoiceOnAPhone() =
        onMapper {
            modules = listOf(network, ScriptedReceivers(hasPorts = false), FakeUploadModule())
            stored.set(ReceiverSettings.source, ReceiverSettings.MANUAL)
            app.open()
            assertEquals(ReceiverSettings.MANUAL, stored.observe(ReceiverSettings.source).value)
        }

    /** Such as after the build for Google Play was replaced by another one. */
    @Test
    fun aReceiverThatThisPhoneDoesNotHaveIsNoChoice() =
        onMapper {
            modules = listOf(network, ScriptedReceivers(hasPorts = false), FakeUploadModule())
            stored.set(ReceiverSettings.source, "position-gone")
            app.open()
            assertEquals("position-fake", stored.observe(ReceiverSettings.source).value)
        }

    @Test
    fun aComputerChoosesNoReceiverByItself() =
        onMapper {
            app.open()
            assertEquals("", stored.observe(ReceiverSettings.source).value)
        }
}
