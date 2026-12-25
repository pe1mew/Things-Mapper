// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.desktop

import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef

internal class MemoryKeyring : Keyring {
    val stored = mutableMapOf<SecretRef, Secret>()
    var works = true

    private fun check() {
        if (!works) throw KeyringException(IllegalStateException("locked"))
    }

    override fun put(
        ref: SecretRef,
        value: Secret,
    ) {
        check()
        stored[ref] = value
    }

    override fun get(ref: SecretRef): Secret? {
        check()
        return stored[ref]
    }

    override fun delete(ref: SecretRef) {
        check()
        stored.remove(ref)
    }

    override fun close() = Unit
}
