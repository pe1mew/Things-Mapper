// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import app.cash.sqldelight.db.QueryResult
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.EventKind
import nl.pe1mew.thingsmapper.core.MeasurementFlag
import nl.pe1mew.thingsmapper.core.Modulation
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.PauseReason
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionMethod
import nl.pe1mew.thingsmapper.core.PositionMode
import nl.pe1mew.thingsmapper.core.SessionEnd
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.WithheldReason
import nl.pe1mew.thingsmapper.testing.TestClock
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.exampleSession
import java.nio.file.Files
import kotlin.enums.EnumEntries
import kotlin.test.Test
import kotlin.test.assertEquals

/** What databases hold already: a change here needs a migration. */
class StoredFormTest {
    @Test
    fun everyFlagHasItsBit() =
        runBlocking {
            val folder = Files.createTempDirectory("things-mapper")
            val database = openDatabase(folder.resolve("test.db"), TestClock())
            database.sessions.start(exampleSession())
            MeasurementFlag.entries.forEach {
                database.storage().store(exampleMeasurement(it.name).copy(flags = setOf(it)))
            }
            val read = { id: String ->
                val sql = "SELECT flags FROM measurement WHERE id = '$id'"
                database.access.driver
                    .executeQuery(null, sql, {
                        QueryResult.Value(
                            it.run {
                                next()
                                getLong(0)
                            },
                        )
                    }, 0)
                    .value
            }
            val bits = listOf("DUPLICATE", "LATE", "TIME_ESTIMATED", "TIME_AT_ARRIVAL", "TIME_UNSYNCED").map(read)
            assertEquals(listOf<Long?>(1, 2, 4, 8, 16), bits)
            database.close()
            folder.toFile().deleteRecursively()
            Unit
        }

    @Test
    fun theWordsStayTheSame() {
        assertWords("STOP ERROR INTERRUPTED", SessionEnd.entries)
        assertWords("LORA FSK LR_FHSS", Modulation.entries)
        assertWords("INTERPOLATED NEAREST PROJECTED ARRIVAL NODE", PositionMethod.entries)
        assertWords("NOT_DECODED NO_FIELDS NO_FIX", NoPositionReason.entries)
        assertWords("PENDING IN_FLIGHT DONE RETRY REJECTED EXPIRED DISCARDED WITHHELD", OutboxState.entries)
        assertWords("TTNMAPPER CUSTOM", TargetId.entries)
        assertWords("SATELLITES ACCURACY HDOP POSITION", WithheldReason.entries)
        assertWords("ENDPOINT_NOT_FOUND ACCESS_REFUSED UNEXPECTED_ANSWER NO_ANSWER", PauseReason.entries)
        assertWords("TTS_V3 CHIRPSTACK_V4 TTS_V3_PROXY CHIRPSTACK_V4_PROXY", NetworkServerType.entries)
        assertWords("APP NODE", PositionMode.entries)
        assertWords("APP SESSION LINK POSITION UPLOAD PARSE_ERROR QUEUE", EventKind.entries)
        assertEquals("gps nmea car fused network manual node", PositionLabel.entries.joinToString(" ") { it.label })
    }

    private fun assertWords(
        words: String,
        entries: EnumEntries<*>,
    ) = assertEquals(words, entries.joinToString(" ") { it.name })
}
