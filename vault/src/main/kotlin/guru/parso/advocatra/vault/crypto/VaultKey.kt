// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.crypto

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class VaultKeyException(message: String) : Exception(message)

/**
 * Generate, wrap and unwrap the vault master key. Wrapping is
 * AES-256-GCM (`iv || ciphertext+tag`), not AES-KW -- switched for
 * cross-platform interop since neither CryptoKit nor the JDK has a
 * portable AES-KW primitive on every platform this manifest is shared
 * across; see TECHNICAL-DESIGN.md §5 and `packages/crypto/src/vault-key.ts`,
 * which this mirrors exactly (independently implemented, verified
 * byte-identical -- see CrossPlatformFixtureVectorsTest.kt).
 */
object VaultKey {
    private const val IV_LENGTH_BYTES = 12
    private const val TAG_LENGTH_BYTES = 16
    private const val TAG_LENGTH_BITS = 128
    private val random = SecureRandom()

    fun generateMasterKeyMaterial(): ByteArray {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return bytes
    }

    fun wrap(material: ByteArray, kek: ByteArray): ByteArray {
        val iv = ByteArray(IV_LENGTH_BYTES)
        random.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(kek, "AES"), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val ciphertextAndTag = cipher.doFinal(material)
        return iv + ciphertextAndTag
    }

    fun unwrap(wrapped: ByteArray, kek: ByteArray): ByteArray {
        if (wrapped.size <= IV_LENGTH_BYTES + TAG_LENGTH_BYTES) {
            throw VaultKeyException("malformed wrapped key")
        }
        val iv = wrapped.copyOfRange(0, IV_LENGTH_BYTES)
        val ciphertextAndTag = wrapped.copyOfRange(IV_LENGTH_BYTES, wrapped.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(kek, "AES"), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        return cipher.doFinal(ciphertextAndTag)
    }
}
