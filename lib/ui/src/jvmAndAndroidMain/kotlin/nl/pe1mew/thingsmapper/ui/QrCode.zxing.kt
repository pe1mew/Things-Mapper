// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

internal actual fun qrCode(text: String): QrCode? =
    // With less to repair more fits in
    listOf(ErrorCorrectionLevel.M, ErrorCorrectionLevel.L).firstNotNullOfOrNull { encode(text, it) }

private fun encode(
    text: String,
    level: ErrorCorrectionLevel,
): QrCode? =
    try {
        val squares = Encoder.encode(text, level, mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")).matrix
        val size = squares.width
        QrCode(size, BooleanArray(size * size) { squares[it % size, it / size].toInt() == 1 })
    } catch (_: WriterException) {
        null
    }
