// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vaultflow

/**
 * Persists the unwrapped vault master key locally so the app doesn't need
 * the passphrase/recovery code on every launch -- the direct Android
 * analog of iOS's Keychain-backed key storage (see AdvocatraVault's
 * VaultKeychain there). An injected port, not a concrete type, so
 * VaultViewModel's stage logic is plain-JVM testable against a fake --
 * only the real KeystoreVaultKeyStorage implementation touches
 * android.* or the Keystore.
 */
interface VaultKeyStorage {
    fun load(): ByteArray?

    fun save(masterKeyMaterial: ByteArray)

    fun clear()
}
