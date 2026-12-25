// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.StateFlow

/** Who sees a setting or a field of a profile (REQ-F-197). */
public enum class DetailLevel {
    BASIC,

    /** Only with *Show all settings*, or when it is not at its default. */
    ALL,
    ;

    /** The only rule for what the screens show, so that nothing works unseen (FDS-12.2). */
    public fun isShown(
        showAll: Boolean,
        isDefault: Boolean,
    ): Boolean = this == BASIC || showAll || !isDefault
}

/** A setting with its [name] in the file, its [default] and how it is written as text. */
public class SettingKey<T> private constructor(
    public val name: String,
    public val default: T,
    public val level: DetailLevel,
    private val write: (T) -> String,
    private val read: (String) -> T?,
) {
    public fun toText(value: T): String = write(value)

    /** A text that is no value of this setting counts as not set. */
    public fun fromText(text: String?): T = text?.let(read) ?: default

    public companion object {
        public fun flag(
            name: String,
            level: DetailLevel,
            default: Boolean,
        ): SettingKey<Boolean> = SettingKey(name, default, level, Boolean::toString, String::toBooleanStrictOrNull)

        public fun number(
            name: String,
            level: DetailLevel,
            default: Int,
        ): SettingKey<Int> = SettingKey(name, default, level, Int::toString, String::toIntOrNull)

        /** A number that may be absent. */
        public fun decimal(
            name: String,
            level: DetailLevel,
        ): SettingKey<Double?> = SettingKey(name, null, level, { it?.toString().orEmpty() }, String::toDoubleOrNull)

        public fun text(
            name: String,
            level: DetailLevel,
            default: String,
        ): SettingKey<String> = SettingKey(name, default, level, { it }, { it })

        /** One of the [entries] of an enumeration, kept under its name. */
        public fun <E : Enum<E>> choice(
            name: String,
            level: DetailLevel,
            default: E,
            entries: List<E>,
        ): SettingKey<E> = SettingKey(name, default, level, { it.name }, { text -> entries.find { it.name == text } })
    }
}

public interface SettingsStore {
    public fun <T> observe(key: SettingKey<T>): StateFlow<T>

    /** Returns when the value is stored. */
    public suspend fun <T> set(
        key: SettingKey<T>,
        value: T,
    )

    /** Set by the owner of the device in a provisioning file: the user sees it and cannot change it (FDS §3.7). */
    public fun isFixed(key: SettingKey<*>): Boolean = false
}
