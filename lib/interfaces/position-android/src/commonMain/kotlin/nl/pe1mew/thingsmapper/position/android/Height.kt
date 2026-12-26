// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.android

/**
 * How far the sea level lies above the ellipsoid here, in metres, out of a `GGA` sentence of the receiver of the phone
 * (document 13 §5). Null for any other sentence, and for one without a position. The checksum is not looked at: the
 * text comes through a call of Android and not over a wire.
 */
internal fun geoidalSeparation(sentence: String): Double? {
    val fields = sentence.substringBefore('*').split(',')
    val isPlaced = fields[0].endsWith("GGA") && fields.getOrNull(QUALITY).let { !it.isNullOrEmpty() && it != "0" }
    return fields.getOrNull(SEPARATION)?.takeIf { isPlaced && fields.getOrNull(UNIT) == "M" }?.toDoubleOrNull()
}

private const val QUALITY = 6
private const val SEPARATION = 11
private const val UNIT = 12
