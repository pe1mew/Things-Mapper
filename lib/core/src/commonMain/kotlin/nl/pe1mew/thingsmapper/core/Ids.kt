// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.jvm.JvmInline

@JvmInline
public value class MeasurementId(
    public val value: String,
)

@JvmInline
public value class SessionId(
    public val value: String,
)

@JvmInline
public value class ProfileId(
    public val value: String,
) {
    /** Set by the owner of the device in the provisioning file: the user sees such a profile and cannot change it. */
    public val isOfFile: Boolean get() = value.startsWith(OF_FILE)

    public companion object {
        private const val OF_FILE = "file:"

        /** The profile of the provisioning file with this [name], the same after every start. */
        public fun ofFile(name: String): ProfileId = ProfileId(OF_FILE + name)
    }
}

/** One configured set of node, network source and upload targets (ADR-0014). */
@JvmInline
public value class BindingId(
    public val value: String,
)

/** The id that every installed copy makes for itself and never shares (REQ-C-012, FDS §3.8). */
@JvmInline
public value class InstallationId(
    public val value: String,
) {
    init {
        require(value.isNotBlank()) { "an installation id is never empty" }
    }
}

/** An EUI as 16 upper-case hexadecimal characters (REQ-F-047). */
@JvmInline
public value class Eui private constructor(
    public val value: String,
) {
    override fun toString(): String = value

    public companion object {
        private val pattern = Regex("[0-9A-Fa-f]{16}")
        private const val GATEWAY_PREFIX = "eui-"

        /** Returns null when [text] is not 16 hexadecimal characters. */
        public fun parse(text: String): Eui? = text.takeIf(pattern::matches)?.let { Eui(it.uppercase()) }

        /** Derives the EUI from a gateway id such as `eui-b827ebfffe123456` (FDS §3.3 rule 5). */
        public fun fromGatewayId(gatewayId: String): Eui? =
            gatewayId
                .takeIf { it.startsWith(GATEWAY_PREFIX, ignoreCase = true) }
                ?.let { parse(it.drop(GATEWAY_PREFIX.length)) }
    }
}
