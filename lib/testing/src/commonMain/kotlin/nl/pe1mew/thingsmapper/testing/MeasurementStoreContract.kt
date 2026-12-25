// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestResult
import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.DeviceIds
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Gateway
import nl.pe1mew.thingsmapper.core.GatewayLocation
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.MeasurementId
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.Place
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionMethod
import nl.pe1mew.thingsmapper.core.RadioParams
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.StoredUplink
import nl.pe1mew.thingsmapper.core.TargetId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val MANY = 1203

public abstract class MeasurementStoreContract : StorageContract() {
    private val session = SessionId("session-1")

    @Test
    public fun aMeasurementComesBackAsItWas(): TestResult =
        test {
            sessions.start(exampleSession())
            val full = exampleMeasurement()
            store(full)
            store(bare)
            assertEquals(listOf(full, bare), measurements.measurements(session).toList())
            assertEquals(full, measurements.measurement(full.id))
            assertNull(measurements.measurement(MeasurementId("another")))
        }

    /** More than one page, and pages that end amid measurements of one time. */
    @Test
    public fun aLongSessionComesInTheOrderOfTime(): TestResult =
        test {
            sessions.start(exampleSession())
            val ids = (0..<MANY).map { it.toString().padStart(5, '0') }
            ids.shuffled(kotlin.random.Random(1)).forEach { id ->
                store(exampleMeasurement(id, seconds = id.toInt() / 7, receptions = listOf(exampleReception(id))))
            }
            val read = measurements.measurements(session).toList()
            assertEquals(ids, read.map { it.id.value })
            assertEquals(ids, read.map { it.receptions.single().gatewayId })
            assertEquals(
                ids.take(3),
                measurements
                    .measurements(session)
                    .take(3)
                    .toList()
                    .map { it.id.value },
            )
        }

    /** TC-ST-01: the second item breaks the rules of the table when the rest is written already. */
    @Test
    public fun anUplinkIsStoredAsAWholeOrNotAtAll(): TestResult =
        test {
            sessions.start(exampleSession())
            val gateway = Gateway.of(exampleReception(), exampleTime(1))
            val uplink = StoredUplink(exampleMeasurement(), listOf(gateway), listOf(exampleItem(), exampleItem()))
            assertFails { measurements.storeUplink(uplink) }
            assertEquals(emptyList(), measurements.measurements(session).toList())
            assertEquals(emptyList(), measurements.gateways())
            assertEquals(emptyList(), outbox.nextBatch(TargetId.CUSTOM, 9))
            measurements.storeUplink(uplink.copy(outbox = listOf(exampleItem())))
            assertEquals(listOf(uplink.measurement), measurements.measurements(session).toList())
        }

    /** FDS-12.3: also over a session, and not what came in last but has no position. */
    @Test
    public fun theNewestPlaceIsThatOfTheLastPosition(): TestResult =
        test {
            assertEquals(null, measurements.newestPlace())
            sessions.start(exampleSession())
            sessions.start(exampleSession("session-2"))

            suspend fun storeAt(
                id: String,
                seconds: Int,
                lat: Double?,
            ) = store(
                exampleMeasurement(
                    id,
                    session = if (id == "m-1") "session-1" else "session-2",
                    position = lat?.let { examplePosition().copy(lat = it) },
                ).copy(receivedAt = exampleTime(seconds)),
            )
            storeAt("m-1", 20, 52.0)
            storeAt("m-2", 30, 53.0)
            storeAt("m-3", 10, 54.0)
            storeAt("m-4", 40, null)
            assertEquals(Place(53.0, examplePosition().lon), measurements.newestPlace())
        }

    @Test
    public fun aMeasurementNeedsItsSession(): TestResult = test { assertFails { store(exampleMeasurement()) } }

    @Test
    public fun aProvisionalPositionSettlesOnce(): TestResult =
        test {
            sessions.start(exampleSession())
            val guess = exampleMeasurement(position = examplePosition(PositionMethod.PROJECTED))
            store(guess)
            store(exampleMeasurement("m-2"))
            assertEquals(listOf(guess), measurements.provisional(session))
            assertEquals(emptyList(), outbox.nextBatch(TargetId.CUSTOM, 9))
            val final =
                guess.copy(
                    position = examplePosition(PositionMethod.NEAREST).copy(lat = 51.0),
                    positionAgeMs = 7,
                )
            measurements.settle(final, listOf(exampleItem()))
            measurements.settle(final.copy(position = examplePosition()), listOf(exampleItem()))
            assertEquals(final, measurements.measurements(session).toList().first())
            assertEquals(emptyList(), measurements.provisional(session))
            assertEquals(1, outbox.nextBatch(TargetId.CUSTOM, 9).size)
        }

    /** FDS-3.5; the position settles after it, so the merge leaves that alone. */
    @Test
    public fun aCopyOfAnUplinkAddsItsReceptionsUntilItIsSent(): TestResult =
        test {
            sessions.start(exampleSession())
            val first = exampleMeasurement(position = examplePosition(PositionMethod.PROJECTED))
            store(first)
            val more = first.receptions + exampleReception("gw-3").copy(rssi = Dbm(-50.0), viaPacketBroker = false)
            val merged = first.copy(receptions = more, bestLevel = Dbm(-57.25), pbOnly = false)
            val gateway = Gateway.of(more.last(), exampleTime(1))
            assertTrue(measurements.merge(merged.copy(position = examplePosition()), listOf(gateway)))
            assertEquals(listOf(merged), measurements.measurements(session).toList())
            assertEquals(listOf(gateway), measurements.gateways())
            listOf(OutboxState.IN_FLIGHT, OutboxState.DONE).forEach { state ->
                val sent = exampleMeasurement(state.name, seconds = 2)
                store(sent, exampleItem(state.name, state = state))
                val changed = sent.copy(receptions = more, bestLevel = null)
                assertFalse(measurements.merge(changed, listOf(gateway.copy(receptions = 9))))
                assertEquals(sent, measurements.measurements(session).toList().single { it.id == sent.id })
            }
            assertEquals(listOf(gateway), measurements.gateways())
        }

    @Test
    public fun aMeasurementMaySettleWithoutAPosition(): TestResult =
        test {
            sessions.start(exampleSession())
            val guess = exampleMeasurement(position = examplePosition(PositionMethod.PROJECTED))
            store(guess)
            val final = guess.copy(position = null, positionAgeMs = null)
            measurements.settle(final, emptyList())
            assertEquals(listOf(final), measurements.measurements(session).toList())
        }

    @Test
    public fun theGatewayRegistryKeepsTheLatest(): TestResult =
        test {
            sessions.start(exampleSession())
            val old = Gateway.of(exampleReception(), exampleTime(1))
            val new = old.updatedBy(exampleReception().copy(location = GatewayLocation(1.5, 2.5)), exampleTime(9))
            val bare = Gateway.of(bare.receptions.single(), exampleTime(2))
            measurements.storeUplink(StoredUplink(exampleMeasurement(), listOf(old, bare), emptyList()))
            measurements.storeUplink(StoredUplink(exampleMeasurement("m-2"), listOf(new, bare), emptyList()))
            assertEquals(listOf(bare, new), measurements.gateways())
        }

    @Test
    public fun theTrackComesBackAsItWas(): TestResult =
        test {
            sessions.start(exampleSession())
            sessions.start(exampleSession("other"))
            val bareFix =
                nl.pe1mew.thingsmapper.core
                    .Fix(exampleTime(3), 52.0, 5.0, PositionLabel.MANUAL)
            val track = listOf(exampleFix(1), exampleFix(2), bareFix, exampleFix(4))
            track.reversed().forEach { fixes.append(session, it) }
            fixes.append(SessionId("other"), exampleFix(2, lat = 1.0))
            // The same second once more: the later one counts
            fixes.append(session, exampleFix(2, lat = 53.0))
            val expected = listOf(exampleFix(2, lat = 53.0), bareFix)
            assertEquals(expected, fixes.between(session, exampleTime(2), exampleTime(3)))
        }

    /** With as little in it as a network may leave. */
    private val bare: Measurement =
        exampleMeasurement(
            "m-2",
            position = null,
            receptions =
                listOf(
                    nl.pe1mew.thingsmapper.core
                        .Reception("gw-bare"),
                ),
        ).copy(
            networkId = null,
            device = DeviceIds(null, null, null),
            receptionTime = null,
            fPort = null,
            fCnt = null,
            radio = RadioParams(),
            positionAgeMs = null,
            noPositionReason = NoPositionReason.NO_FIX,
            deliveryDelayMs = null,
            bestLevel = null,
            pbOnly = false,
            experiment = null,
            flags = emptySet(),
            time = EpochNanos(exampleTime(1).value + 1),
        )
}
