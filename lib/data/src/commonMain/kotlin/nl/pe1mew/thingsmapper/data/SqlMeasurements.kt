// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import nl.pe1mew.thingsmapper.core.Gateway
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.MeasurementId
import nl.pe1mew.thingsmapper.core.MeasurementStore
import nl.pe1mew.thingsmapper.core.OutboxItem
import nl.pe1mew.thingsmapper.core.Place
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.core.StoredUplink
import nl.pe1mew.thingsmapper.data.db.ThingsMapperDb
import nl.pe1mew.thingsmapper.data.db.Measurement as MeasurementRow

/** SQLite 3.18 takes at most 999 values in a statement. */
private const val PAGE = 500

internal class SqlMeasurements(
    private val access: DbAccess,
) : MeasurementStore {
    override suspend fun storeUplink(uplink: StoredUplink) {
        val measurement = uplink.measurement
        access.write {
            measurementQueries.insert(measurement.toRow())
            measurement.receptions.forEachIndexed { index, reception ->
                receptionQueries.insert(reception.toRow(measurement.id, index))
            }
            uplink.gateways.forEach { gatewayQueries.save(it.toRow()) }
            queue(measurement, uplink.outbox)
        }
    }

    override suspend fun settle(
        measurement: Measurement,
        outbox: List<OutboxItem>,
    ) {
        access.write { if (settle(measurement.toRow()) > 0) queue(measurement, outbox) }
    }

    override suspend fun merge(
        measurement: Measurement,
        gateways: List<Gateway>,
    ): Boolean =
        access.write {
            val row = measurement.toRow()
            val isOpen = measurementQueries.merge(row.best_level, row.pb_only, row.id).value > 0
            if (isOpen) {
                measurement.receptions.forEachIndexed { index, reception ->
                    receptionQueries.save(reception.toRow(measurement.id, index))
                }
                gateways.forEach { gatewayQueries.save(it.toRow()) }
            }
            isOpen
        }

    override fun measurements(session: SessionId): Flow<Measurement> =
        flow {
            var last: MeasurementRow? = null
            do {
                val time = last?.time ?: Long.MIN_VALUE
                val id = last?.id.orEmpty()
                val page =
                    access.read {
                        measurementQueries
                            .page(
                                session.value,
                                time,
                                id,
                                PAGE.toLong(),
                            ).executeAsList()
                    }
                access.read { withReceptions(page) }.forEach { emit(it) }
                last = page.lastOrNull()
            } while (page.size == PAGE)
        }

    override suspend fun measurement(id: MeasurementId): Measurement? =
        access.read { withReceptions(measurementQueries.byId(id.value).executeAsList()).singleOrNull() }

    override suspend fun provisional(session: SessionId): List<Measurement> =
        access.read {
            measurementQueries
                .provisional(session.value)
                .executeAsList()
                .chunked(PAGE)
                .flatMap { withReceptions(it) }
        }

    override suspend fun newestPlace(): Place? =
        access.read { measurementQueries.newestPlace(::Place).executeAsOneOrNull() }

    override suspend fun gateways(): List<Gateway> =
        access.read { gatewayQueries.all().executeAsList().map { it.toModel() } }
}

private fun ThingsMapperDb.queue(
    measurement: Measurement,
    items: List<OutboxItem>,
) {
    items.forEach { outboxQueries.insert(it.toRow(createdAt = measurement.receivedAt)) }
}

private fun ThingsMapperDb.withReceptions(rows: List<MeasurementRow>): List<Measurement> {
    val receptions = receptionQueries.ofMeasurements(rows.map { it.id }).executeAsList().groupBy { it.measurement_id }
    return rows.map { row -> row.toModel(receptions[row.id].orEmpty().map { it.toModel() }) }
}

/** Returns 0 when the measurement has settled already. */
private fun ThingsMapperDb.settle(row: MeasurementRow): Long =
    measurementQueries
        .settle(
            lat = row.lat,
            lon = row.lon,
            alt = row.alt,
            accuracy_m = row.accuracy_m,
            hdop = row.hdop,
            satellites = row.satellites,
            speed = row.speed,
            bearing = row.bearing,
            fix_time = row.fix_time,
            position_source = row.position_source,
            position_age_ms = row.position_age_ms,
            position_method = row.position_method,
            id = row.id,
        ).value
