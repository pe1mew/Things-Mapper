// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.StateFlow

/** A setting with its [name] in the file, its [default] and how it is written as text. */
public class SettingKey<T> private constructor(
    public val name: String,
    public val default: T,
    private val write: (T) -> String,
    private val read: (String) -> T?,
) {
    public fun toText(value: T): String = write(value)

    /** A text that is no value of this setting counts as not set. */
    public fun fromText(text: String?): T = text?.let(read) ?: default

    public companion object {
        public fun flag(
            name: String,
            default: Boolean,
        ): SettingKey<Boolean> = SettingKey(name, default, Boolean::toString, String::toBooleanStrictOrNull)

        public fun number(
            name: String,
            default: Int,
        ): SettingKey<Int> = SettingKey(name, default, Int::toString, String::toIntOrNull)

        public fun text(
            name: String,
            default: String,
        ): SettingKey<String> = SettingKey(name, default, { it }, { it })

        /** One of the [entries] of an enumeration, kept under its name. */
        public fun <E : Enum<E>> choice(
            name: String,
            default: E,
            entries: List<E>,
        ): SettingKey<E> = SettingKey(name, default, { it.name }, { text -> entries.find { it.name == text } })
    }
}

public interface SettingsStore {
    public fun <T> observe(key: SettingKey<T>): StateFlow<T>

    /** Returns when the value is stored. */
    public suspend fun <T> set(
        key: SettingKey<T>,
        value: T,
    )
}
