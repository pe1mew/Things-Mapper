// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import nl.pe1mew.thingsmapper.core.Log
import nl.pe1mew.thingsmapper.core.LogLevel
import nl.pe1mew.thingsmapper.core.Redactor
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.logging.FileHandler
import java.util.logging.Formatter
import java.util.logging.Level
import java.util.logging.LogRecord

/**
 * The log in files of at most [size] bytes in [folder]; the oldest of [count] goes when a new one is needed (TDS-9.3).
 * Every line passes the [redactor].
 */
public class LogFiles(
    folder: Path,
    private val redactor: Redactor,
    size: Int = TEN_MB,
    count: Int = 5,
    private val least: () -> LogLevel = { LogLevel.INFO },
) : Log,
    AutoCloseable {
    private val handler =
        FileHandler("${Files.createDirectories(folder)}/thingsmapper.%g.log", size, count, true).apply {
            encoding = "UTF-8"
            level = Level.ALL
            formatter =
                object : Formatter() {
                    override fun format(record: LogRecord) = record.message
                }
        }

    override fun log(
        level: LogLevel,
        tag: String,
        throwable: Throwable?,
        message: () -> String,
    ) {
        if (level < least()) return
        val time = Instant.now().truncatedTo(ChronoUnit.MILLIS)
        val error = throwable?.let { "\n" + it.stackTraceToString().trimEnd() }.orEmpty()
        val text = redactor.clean(message() + error)
        // A line break in a text from outside must not look like a line of the app
        handler.publish(LogRecord(Level.INFO, "$time $level $tag: ${text.replace("\n", "\n    ")}\n"))
    }

    override fun close(): Unit = handler.close()

    private companion object {
        const val TEN_MB = 10_000_000
    }
}
