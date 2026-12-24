// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.core.SettingKey
import nl.pe1mew.thingsmapper.core.SettingsStore
import okio.Path.Companion.toPath
import kotlin.concurrent.Volatile

/** The settings in the file at [path], one `name=value` in a line; written anew at every change. */
public class FileSettings(
    path: String,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : SettingsStore {
    private val file = AtomicFile(path.toPath())
    private val lock = Mutex()

    /** Also names that this version does not know: a newer one may have written them. */
    @Volatile
    private var texts: Map<String, String> = parse(file.read().orEmpty())
    private val flows = MutableStateFlow(emptyMap<String, MutableStateFlow<Any?>>())

    @Suppress("UNCHECKED_CAST") // A name has one key, and only that key puts values in its flow
    override fun <T> observe(key: SettingKey<T>): StateFlow<T> = flow(key).asStateFlow() as StateFlow<T>

    override suspend fun <T> set(
        key: SettingKey<T>,
        value: T,
    ) {
        lock.withLock {
            val changed = texts + (key.name to key.toText(value))
            withContext(io) { file.write(format(changed)) }
            texts = changed
            flow(key).value = value
        }
    }

    private fun flow(key: SettingKey<*>): MutableStateFlow<Any?> {
        val new = MutableStateFlow<Any?>(key.fromText(texts[key.name]))
        return flows.updateAndGet { if (key.name in it) it else it + (key.name to new) }.getValue(key.name)
    }
}

private val escapes = mapOf('\\' to "\\\\", '\n' to "\\n", '\r' to "\\r")

private fun format(texts: Map<String, String>): String =
    texts.entries
        .sortedBy { it.key }
        .joinToString("") { (name, value) ->
            val line = value.map { escapes[it] ?: it.toString() }.joinToString("")
            "$name=$line\n"
        }

private fun parse(text: String): Map<String, String> =
    text
        .lines()
        .filter { '=' in it }
        .associate { it.substringBefore('=') to unescape(it.substringAfter('=')) }

private fun unescape(line: String): String =
    Regex("""\\(.)""").replace(line) {
        when (val c = it.groupValues[1]) {
            "n" -> "\n"
            "r" -> "\r"
            else -> c
        }
    }
