// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.runTest
import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EventStore
import nl.pe1mew.thingsmapper.core.FixStore
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.MeasurementStore
import nl.pe1mew.thingsmapper.core.OutboxItem
import nl.pe1mew.thingsmapper.core.OutboxStore
import nl.pe1mew.thingsmapper.core.ProfileStore
import nl.pe1mew.thingsmapper.core.SessionStore
import nl.pe1mew.thingsmapper.core.StoredUplink
import nl.pe1mew.thingsmapper.core.TargetStateStore

/** The stores of one database. */
public data class Storage(
    public val sessions: SessionStore,
    public val measurements: MeasurementStore,
    public val fixes: FixStore,
    public val outbox: OutboxStore,
    public val targets: TargetStateStore,
    public val profiles: ProfileStore,
    public val events: EventStore,
) {
    public suspend fun store(
        measurement: Measurement,
        vararg outbox: OutboxItem,
    ) {
        measurements.storeUplink(StoredUplink(measurement, gateways = emptyList(), outbox = outbox.toList()))
    }
}

/** What every contract suite of a store needs; each platform runs all of them on its own database. */
public abstract class StorageContract {
    protected val clock: TestClock = TestClock()

    /** Runs [test] on a database that is new and empty, and removes it. */
    protected abstract suspend fun withStorage(
        clock: Clock,
        test: suspend (Storage) -> Unit,
    )

    protected fun test(block: suspend Storage.() -> Unit): TestResult = runTest { withStorage(clock) { it.block() } }
}
