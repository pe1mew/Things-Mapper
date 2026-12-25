// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the owner of the device has set in a provisioning file (FDS §3.7): it wins over what is stored. */
public class FixedValues {
    private val texts = mutableMapOf<String, String>()
    private val secrets = mutableMapOf<SecretRef, Secret>()

    public operator fun <T> set(
        key: SettingKey<T>,
        value: T,
    ) {
        texts[key.name] = key.toText(value)
    }

    public operator fun set(
        ref: SecretRef,
        value: Secret,
    ) {
        secrets[ref] = value
    }

    public operator fun contains(key: SettingKey<*>): Boolean = key.name in texts

    /** The settings as the app sees them; [stored] keeps what the file does not set. */
    public fun over(stored: SettingsStore): SettingsStore = FixedSettings(texts.toMap(), stored)

    /** The secrets of the file stay in memory: they are never written (REQ-F-131). */
    public fun over(stored: SecretStore): SecretStore = FixedSecrets(secrets.toMap(), stored)
}

private class FixedSettings(
    private val texts: Map<String, String>,
    private val stored: SettingsStore,
) : SettingsStore {
    override fun <T> observe(key: SettingKey<T>): StateFlow<T> =
        texts[key.name]?.let { MutableStateFlow(key.fromText(it)).asStateFlow() } ?: stored.observe(key)

    override suspend fun <T> set(
        key: SettingKey<T>,
        value: T,
    ) {
        check(!isFixed(key)) { "${key.name} is set by the provisioning file" }
        stored.set(key, value)
    }

    override fun isFixed(key: SettingKey<*>): Boolean = key.name in texts
}

private class FixedSecrets(
    private val secrets: Map<SecretRef, Secret>,
    private val stored: SecretStore,
) : SecretStore {
    override suspend fun put(
        ref: SecretRef,
        value: Secret,
    ) {
        check(ref !in secrets) { "${ref.value} is set by the provisioning file" }
        stored.put(ref, value)
    }

    override suspend fun get(ref: SecretRef): Secret? = secrets[ref] ?: stored.get(ref)

    override suspend fun delete(ref: SecretRef) {
        check(ref !in secrets) { "${ref.value} is set by the provisioning file" }
        stored.delete(ref)
    }
}
