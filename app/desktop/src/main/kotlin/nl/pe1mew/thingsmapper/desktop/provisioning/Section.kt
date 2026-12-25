// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop.provisioning

import org.tomlj.TomlArray
import org.tomlj.TomlTable

/** A table of the file. It remembers what was asked for, so that [end] can tell what nobody knows. */
internal class Section(
    private val table: TomlTable,
    private val path: String,
    private val problems: MutableList<ProvisioningProblem>,
) {
    private val asked = mutableSetOf<String>()

    val keys: Set<String> get() = table.keySet()

    /** How many problems there are so far that leave out what they are about. */
    val faults: Int get() = problems.count { it.kind.leavesOut }

    fun has(key: String): Boolean = table.contains(listOf(key))

    /** Null when it is not there, or not of the type [T], which is reported. */
    inline fun <reified T : Any> value(
        key: String,
        expected: String,
    ): T? {
        val value = ask(key)
        if (value != null && value !is T) report(ProblemKind.WRONG_TYPE, key, expected)
        return value as? T
    }

    fun ask(key: String): Any? {
        asked += key
        return table.get(listOf(key))
    }

    fun child(
        key: String,
        table: TomlTable,
    ) = Section(table, "$path$key.", problems)

    fun report(
        kind: ProblemKind,
        key: String,
        detail: String = "",
    ) {
        problems += ProvisioningProblem(kind, path + key, lineOf(key) ?: keys.mapNotNull(::lineOf).minOrNull(), detail)
    }

    private fun lineOf(key: String): Int? = if (has(key)) table.inputPositionOf(listOf(key))?.line() else null

    /** Reports what is there and was not asked for. Those in [later] are for another version. */
    fun end(later: Set<String> = emptySet()) {
        (keys - asked).forEach { key ->
            val kind =
                when (key) {
                    "installation_id" -> ProblemKind.INSTALLATION_ID
                    in later -> ProblemKind.NOT_YET
                    else -> ProblemKind.UNKNOWN_KEY
                }
            report(kind, key)
        }
    }
}

internal fun Section.text(key: String): String? = value(key, "text")

internal fun Section.required(key: String): String? {
    val text = text(key)
    if (!has(key) || text?.isBlank() == true) report(ProblemKind.MISSING, key)
    return text?.ifBlank { null }
}

internal fun Section.flag(key: String): Boolean? = value(key, "true or false")

internal fun Section.whole(
    key: String,
    allowed: IntRange,
): Int? {
    val number: Long? = value(key, "whole number")
    if (number != null && number !in allowed.first..allowed.last) report(ProblemKind.WRONG_VALUE, key, "$number")
    return number?.takeIf { it in allowed.first..allowed.last }?.toInt()
}

internal fun Section.decimal(
    key: String,
    allowed: ClosedRange<Double> = -Double.MAX_VALUE..Double.MAX_VALUE,
): Double? {
    val number = value<Number>(key, "number")?.toDouble()
    if (number != null && number !in allowed) report(ProblemKind.WRONG_VALUE, key, "$number")
    return number?.takeIf { it in allowed }
}

internal fun <T> Section.choice(
    key: String,
    choices: Map<String, T>,
): T? {
    val text = text(key)
    if (text != null && text !in choices) {
        report(ProblemKind.WRONG_VALUE, key, "$text, not ${choices.keys.joinToString()}")
    }
    return choices[text]
}

internal fun Section.texts(key: String): List<String> = list(key, "list of texts")

internal fun Section.table(key: String): Section? = value<TomlTable>(key, "table")?.let { child(key, it) }

internal fun Section.tables(key: String): List<Section> = list<TomlTable>(key, "list of tables").map { child(key, it) }

private inline fun <reified T> Section.list(
    key: String,
    expected: String,
): List<T> {
    val values = value<TomlArray>(key, expected)?.let { array -> List(array.size()) { array.get(it) } }.orEmpty()
    if (values.any { it !is T }) report(ProblemKind.WRONG_TYPE, key, expected)
    return values.filterIsInstance<T>()
}
