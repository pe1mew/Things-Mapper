// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.serial

/** The longest sentence that is read, from `$` to the checksum (document 13 §4). */
private const val LONGEST = 120
private const val CHECKSUM_LENGTH = 2
private const val HEX = 16
private const val NAME_LENGTH = 5
private const val BYTE = 0xFF

/** A sentence whose checksum is right. */
internal class Sentence(
    private val fields: List<String>,
) {
    /**
     * `RMC`, `GGA`, `GSA` or another. Null for a sentence of the maker of the receiver, which starts with `P` and
     * may look like one of these.
     */
    val name: String? = fields[0].takeIf { it.length == NAME_LENGTH && !it.startsWith('P') }?.drop(2)

    /** Null when the field is empty or not there. */
    operator fun get(index: Int): String? = fields.getOrNull(index)?.takeIf { it.isNotEmpty() }
}

/** Null when it is too long, or when its checksum is wrong or not there. */
internal fun readSentence(text: String): Sentence? {
    val body = text.drop(1).substringBeforeLast('*', "")
    val checksum = text.substringAfterLast('*', "").takeIf { it.length == CHECKSUM_LENGTH }?.toIntOrNull(HEX)
    val isRight = text.length <= LONGEST && checksum == body.fold(0) { sum, c -> sum xor c.code }
    return if (isRight && body.isNotEmpty()) Sentence(body.split(',')) else null
}

/** Cuts what comes from the port into texts that start with `$` and end before the end of the line. */
internal class Lines {
    private val current = StringBuilder()

    /** What lies outside a sentence is left out, such as the rest of the one that was under way at the start. */
    fun add(
        bytes: ByteArray,
        count: Int,
    ): List<String> {
        val whole = mutableListOf<String>()
        for (index in 0 until count) {
            val c = (bytes[index].toInt() and BYTE).toChar()
            val isEnd = c == '\r' || c == '\n'
            // A new sentence also ends one whose end was lost
            if ((isEnd || c == '$') && current.isNotEmpty()) {
                whole += current.toString()
                current.clear()
            }
            // One character more than allowed is enough to see that it is too long
            val belongs = c == '$' || (current.isNotEmpty() && !isEnd)
            if (belongs && current.length <= LONGEST) current.append(c)
        }
        return whole
    }
}
