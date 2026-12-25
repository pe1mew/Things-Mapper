// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Cleans what goes into the log: what looks like a secret, and every secret that the app has used (TDS-10.2). */
public class Redactor {
    private val known = MutableStateFlow(emptyList<String>())

    /** Of an address the part behind the host is secret; the host may be named. */
    public fun remember(secret: Secret) {
        val text = secret.reveal()
        val part = address.find(text)?.let { text.substring(it.range.last + 1) } ?: text
        // Shorter ones would blacken half of every line
        if (part.length >= SHORTEST) known.update { (it + part).distinct().sortedByDescending(String::length) }
    }

    public fun clean(text: String): String {
        val unknown = known.value.fold(text) { line, secret -> line.replace(secret, MASK) }
        return Redaction.json(unknown).replace(field) { "${it.groupValues[1]}$MASK" }
    }

    /** [store], with every secret that passes through it remembered. */
    public fun watch(store: SecretStore): SecretStore =
        object : SecretStore by store {
            override suspend fun put(
                ref: SecretRef,
                value: Secret,
            ) {
                remember(value)
                store.put(ref, value)
            }

            override suspend fun get(ref: SecretRef): Secret? = store.get(ref)?.also(::remember)
        }

    private companion object {
        const val MASK = "***"
        const val SHORTEST = 4
        val address = Regex("^https?://[^/?#]+", RegexOption.IGNORE_CASE)

        /** `password=…` and `Authorization: Bearer …`, up to the next space or separator. */
        val field =
            Regex(
                """([\w-]*(?:api[_-]?key|password|token|secret|authorization|stream[_-]?code|things-mapper-stream)""" +
                    """[\w-]*\s*[=:]\s*(?:(?:bearer|basic)\s+)?)(?!\*\*\*)[^\s"',;&]+""",
                RegexOption.IGNORE_CASE,
            )
    }
}
