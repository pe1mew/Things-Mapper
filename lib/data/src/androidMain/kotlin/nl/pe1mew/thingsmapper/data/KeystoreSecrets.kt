// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import android.util.Base64
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.core.SecretRef
import nl.pe1mew.thingsmapper.core.SecretStore
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The secrets in the file at [path], sealed with a key that never leaves the Keystore of this phone (TDS-5.4). A
 * secret that cannot be opened any more, as after the file came from another phone, is not there: the app asks again.
 */
public class KeystoreSecrets(
    path: String,
    private val alias: String = "secrets",
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : SecretStore {
    private val file = SecretsFile(path, io)

    override suspend fun put(
        ref: SecretRef,
        value: Secret,
    ): Unit = file.put(ref, withContext(io) { seal(ref, value) })

    override suspend fun get(ref: SecretRef): Secret? = file.get(ref)?.let { withContext(io) { unseal(ref, it) } }

    override suspend fun delete(ref: SecretRef): Unit = file.delete(ref)

    private fun seal(
        ref: SecretRef,
        value: Secret,
    ): String {
        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(Cipher.ENCRYPT_MODE, key() ?: makeKey())
        // A text that was moved to the name of another secret does not open there
        cipher.updateAAD(ref.value.encodeToByteArray())
        return Base64.encodeToString(cipher.iv + cipher.doFinal(value.reveal().encodeToByteArray()), Base64.NO_WRAP)
    }

    private fun unseal(
        ref: SecretRef,
        text: String,
    ): Secret? =
        try {
            val bytes = Base64.decode(text, Base64.NO_WRAP)
            key()?.takeIf { bytes.size > IV_BYTES }?.let {
                val cipher = Cipher.getInstance(CIPHER)
                cipher.init(Cipher.DECRYPT_MODE, it, GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
                cipher.updateAAD(ref.value.encodeToByteArray())
                Secret(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES).decodeToString())
            }
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: ProviderException) {
            // What some phones throw when their Keystore has lost the key
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    private fun key(): SecretKey? =
        KeyStore.getInstance(KEYSTORE).apply { load(null) }.getKey(alias, null) as SecretKey?

    /** In the chip for keys where the phone has one, else in the secure part of its processor. */
    private fun makeKey(): SecretKey =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                generate { setIsStrongBoxBacked(true) }
            } catch (_: StrongBoxUnavailableException) {
                generate {}
            }
        } else {
            generate {}
        }

    private fun generate(more: KeyGenParameterSpec.Builder.() -> Unit): SecretKey {
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val spec =
            KeyGenParameterSpec
                .Builder(alias, purposes)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .apply(more)
                .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply { init(spec) }.generateKey()
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val CIPHER = "AES/GCM/NoPadding"
        const val KEY_BITS = 256
        const val TAG_BITS = 128

        /** What the Keystore chooses for this cipher. */
        const val IV_BYTES = 12
    }
}
