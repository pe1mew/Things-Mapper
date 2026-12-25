// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.OutboxState
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.StoredUplink
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.testing.TestClock
import nl.pe1mew.thingsmapper.testing.exampleFix
import nl.pe1mew.thingsmapper.testing.exampleItem
import nl.pe1mew.thingsmapper.testing.exampleMeasurement
import nl.pe1mew.thingsmapper.testing.exampleTime
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

/**
 * A process that works until it is killed: it stores uplinks, sends what waits, and changes a
 * setting. What it has seen finished it writes to the files `stored` and `sent` of its folder.
 */
fun main(args: Array<String>) =
    runBlocking {
        val folder = Path.of(args[0])
        val run = args[1]
        val database = openDatabase(folder.resolve("test.db"), TestClock(exampleTime(DAY)))
        val storage = database.storage()
        val settings = FileSettings(folder.resolve("settings.properties").toString())
        val session =
            storage.sessions
                .unfinished()
                .single()
                .session.id
        coroutineScope {
            async {
                repeat(Int.MAX_VALUE) {
                    val id = "$run-$it"
                    val uplink = exampleMeasurement(id, session.value, seconds = it)
                    storage.fixes.append(session, exampleFix(it))
                    storage.measurements.storeUplink(StoredUplink(uplink, emptyList(), listOf(exampleItem(id))))
                    folder.note("stored", id)
                    if (it == 0) println("ready")
                }
            }
            async {
                while (true) {
                    val batch = storage.outbox.nextBatch(TargetId.CUSTOM, BATCH)
                    batch.forEach { item ->
                        folder.note("sent", item.measurementId.value)
                        delay(Random.nextInt(ANSWER_MS).milliseconds)
                        storage.outbox.save(item.copy(state = OutboxState.DONE))
                    }
                }
            }
            async { repeat(Int.MAX_VALUE) { settings.set(COUNTER, it) } }
        }
        Unit
    }

internal const val BATCH = 2
private const val ANSWER_MS = 3
private const val DAY = 86_400

internal val COUNTER = SettingKey.number("counter", DetailLevel.BASIC, -1)

/** The system keeps what a killed process has written, unlike after a power cut. */
private fun Path.note(
    name: String,
    line: String,
) {
    Files.writeString(resolve(name), "$line\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND)
}
