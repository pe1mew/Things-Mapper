// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.test.Test
import kotlin.test.assertEquals

class SettingKeyTest {
    private val keys =
        listOf(
            SettingKey.flag("flag", DetailLevel.BASIC, default = true) to listOf(true, false),
            SettingKey.number("number", DetailLevel.BASIC, default = 7) to listOf(0, -1, Int.MAX_VALUE),
            SettingKey.text("text", DetailLevel.BASIC, default = "none") to listOf("", " a=b\n"),
            SettingKey.choice("choice", DetailLevel.BASIC, LogLevel.INFO, LogLevel.entries) to LogLevel.entries,
        )

    @Test
    fun everyValueComesBackFromItsText() {
        fun <T> check(
            key: SettingKey<T>,
            values: List<Any>,
        ) = values.forEach {
            @Suppress("UNCHECKED_CAST")
            assertEquals<Any?>(it, key.fromText(key.toText(it as T)))
        }
        keys.forEach { (key, values) -> check(key, values) }
    }

    @Test
    fun whatIsMissingOrNoValueGivesTheDefault() {
        keys.forEach { (key, _) -> assertEquals<Any?>(key.default, key.fromText(null)) }
        val wrong = keys.filter { (key, _) -> key.name != "text" }
        listOf("", "TRUE", "7.5", "info", "99999999999").forEach { text ->
            wrong.forEach { (key, _) -> assertEquals<Any?>(key.default, key.fromText(text), "${key.name} $text") }
        }
    }
}
