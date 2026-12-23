// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.jvm.JvmInline

/**
 * What every interface module exports (TDS-4.2, ADR-0014): one object that a build
 * includes by its list of interface modules. The fields of its form and the factory
 * for its instances follow with the types they need (WP-2.2, WP-2.3).
 */
public interface InterfaceModule {
    public val id: InterfaceId
    public val kind: InterfaceKind
}

/** Name of an interface module, the same as that of its Gradle module, such as `source-tts-mqtt`. */
@JvmInline
public value class InterfaceId(
    public val value: String,
) {
    init {
        require(pattern.matches(value)) { "'$value' is no name of an interface module" }
    }

    override fun toString(): String = value

    private companion object {
        val pattern = Regex("[a-z][a-z0-9]*(-[a-z0-9]+)+")
    }
}

/** [prefix] is the first part of the names of such modules. */
public enum class InterfaceKind(
    public val prefix: String,
) {
    NETWORK_SOURCE("source"),
    NODE("node"),
    UPLOAD_TARGET("target"),
    POSITION_SOURCE("position"),
}
