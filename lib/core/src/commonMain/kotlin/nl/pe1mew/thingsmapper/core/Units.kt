// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.jvm.JvmInline

/** A power level in dBm, such as an RSSI. */
@JvmInline
public value class Dbm(
    public val value: Double,
)

/** A ratio in dB, such as an SNR. */
@JvmInline
public value class Db(
    public val value: Double,
)
