// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vaultflow

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.Base64

/**
 * The real implementation: the master key material lives in an
 * EncryptedSharedPreferences file, whose own encryption key is held in
 * the Android Keystore (androidx.security wraps the Keystore key
 * management for us -- not hand-rolled, per this project's "port the
 * real, solved design" preference over inventing crypto). Gating actual
 * *access* to this stored key behind a BiometricPrompt is the UI layer's
 * job (see BiometricAuthenticator) -- this class only persists the bytes.
 */
class KeystoreVaultKeyStorage(context: Context) : VaultKeyStorage {
    private val prefs by lazy {
        val masterKey =
            MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
        EncryptedSharedPreferences.create(
            context,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    override fun load(): ByteArray? = prefs.getString(KEY, null)?.let { Base64.getDecoder().decode(it) }

    override fun save(masterKeyMaterial: ByteArray) {
        prefs.edit().putString(KEY, Base64.getEncoder().encodeToString(masterKeyMaterial)).apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    private companion object {
        const val PREFS_FILE_NAME = "advocatra_vault_key_store"
        const val KEY = "master_key_material"
    }
}
