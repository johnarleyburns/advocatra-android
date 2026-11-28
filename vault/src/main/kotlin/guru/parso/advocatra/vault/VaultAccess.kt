// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault

import guru.parso.advocatra.vault.crypto.Hkdf
import guru.parso.advocatra.vault.crypto.Pbkdf2
import guru.parso.advocatra.vault.crypto.RecoveryCode
import guru.parso.advocatra.vault.crypto.VaultKey
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64

class VaultUnlockException : Exception("incorrect passphrase or recovery code")

class CreateVaultResult(
    val manifest: VaultManifest,
    val masterKeyMaterial: ByteArray,
    /** Shown to the user exactly once, here. Never stored, never uploaded. */
    val recoveryCode: String,
)

/**
 * Create and unlock a vault via passphrase or recovery code. Mirrors
 * `packages/vault/src/vault-access.ts`'s `createVault`/`unlockVaultWith*`
 * exactly (same two-independent-KEKs mechanism), independently
 * implemented in Kotlin -- verified byte-identical where cross-platform
 * interop matters (the KEK derivation and the wrap step) against the
 * real web implementation, not just internally consistent. See
 * CrossPlatformFixtureVectorsTest.kt.
 */
object VaultAccess {
    const val DEFAULT_PBKDF2_ITERATIONS = 600_000
    private const val PASSPHRASE_SALT_LENGTH = 16
    private val random = SecureRandom()

    /** Create a brand-new vault: a random master key, wrapped under both a passphrase and a recovery code. */
    fun createVault(vaultId: String, appVersion: String, createdAt: String, passphrase: String): CreateVaultResult {
        val masterKeyMaterial = VaultKey.generateMasterKeyMaterial()

        val salt = randomBytes(PASSPHRASE_SALT_LENGTH)
        val passphraseKek = derivePassphraseKek(passphrase, salt, DEFAULT_PBKDF2_ITERATIONS)
        val wrappedByPassphrase = VaultKey.wrap(masterKeyMaterial, passphraseKek)

        val recoveryCode = RecoveryCode.generate()
        val recoveryKek = deriveRecoveryKek(recoveryCode)
        val wrappedByRecovery = VaultKey.wrap(masterKeyMaterial, recoveryKek)

        val keyEnvelope =
            KeyEnvelope(
                version = 1,
                passphrase =
                    PassphraseKeyEnvelope(
                        kdf = "PBKDF2-SHA256",
                        iterations = DEFAULT_PBKDF2_ITERATIONS,
                        saltBase64 = Base64.getEncoder().encodeToString(salt),
                        wrappedMasterKeyBase64 = Base64.getEncoder().encodeToString(wrappedByPassphrase),
                    ),
                recovery = RecoveryKeyEnvelope(Base64.getEncoder().encodeToString(wrappedByRecovery)),
            )

        val manifest =
            VaultManifest(vaultId = vaultId, appVersion = appVersion, createdAt = createdAt, keyEnvelope = keyEnvelope)
        return CreateVaultResult(manifest, masterKeyMaterial, recoveryCode)
    }

    /** Unlock a vault with its passphrase, returning the vault master key material. */
    fun unlockWithPassphrase(manifest: VaultManifest, passphrase: String): ByteArray {
        val envelope = manifest.keyEnvelope.passphrase
        val salt =
            try {
                Base64.getDecoder().decode(envelope.saltBase64)
            } catch (e: IllegalArgumentException) {
                throw VaultUnlockException()
            }
        val kek = derivePassphraseKek(passphrase, salt, envelope.iterations)
        return unwrap(envelope.wrappedMasterKeyBase64, kek)
    }

    /** Unlock a vault with its recovery code, returning the vault master key material. */
    fun unlockWithRecoveryCode(manifest: VaultManifest, recoveryCode: String): ByteArray {
        val kek = deriveRecoveryKek(recoveryCode)
        return unwrap(manifest.keyEnvelope.recovery.wrappedMasterKeyBase64, kek)
    }

    private fun unwrap(wrappedBase64: String, kek: ByteArray): ByteArray {
        val wrapped =
            try {
                Base64.getDecoder().decode(wrappedBase64)
            } catch (e: IllegalArgumentException) {
                throw VaultUnlockException()
            }
        return try {
            VaultKey.unwrap(wrapped, kek)
        } catch (e: Exception) {
            throw VaultUnlockException()
        }
    }

    private fun derivePassphraseKek(passphrase: String, salt: ByteArray, iterations: Int): ByteArray =
        Pbkdf2.deriveBits(passphrase.toByteArray(StandardCharsets.UTF_8), salt, iterations, 32)

    private fun deriveRecoveryKek(recoveryCode: String): ByteArray {
        val normalized = recoveryCode.trim().uppercase()
        return Hkdf.deriveBits(
            ByteArray(0),
            normalized.toByteArray(StandardCharsets.UTF_8),
            "advocatra/vault/recovery/v1".toByteArray(StandardCharsets.UTF_8),
            32,
        )
    }

    private fun randomBytes(count: Int): ByteArray {
        val bytes = ByteArray(count)
        random.nextBytes(bytes)
        return bytes
    }
}
