// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.crypto

import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors `packages/crypto/src/envelope.ts`'s purpose union. */
@Serializable
enum class EnvelopePurpose {
    @SerialName("records") RECORDS,
    @SerialName("documents") DOCUMENTS,
}

@Serializable
data class EnvelopeAad(
    val vaultId: String,
    val purpose: EnvelopePurpose,
    val schemaVersion: Int,
)

@Serializable
data class EncryptedEnvelope(
    val version: Int = 1,
    val algorithm: String = "AES-256-GCM",
    val iv: String,
    val ciphertext: String,
    val aad: EnvelopeAad,
)

class EnvelopeException(message: String) : Exception(message)

/**
 * Mirrors `packages/crypto/src/envelope.ts`: a versioned AES-256-GCM
 * envelope with AAD binding ({vaultId, purpose, schemaVersion}),
 * canonicalized as the exact same JSON key order and escaping so the
 * authenticated bytes match the web implementation's byte for byte.
 */
object Envelope {
    private const val TAG_LENGTH_BITS = 128
    private const val IV_LENGTH_BYTES = 12
    private val random = SecureRandom()

    private fun purposeValue(purpose: EnvelopePurpose): String =
        when (purpose) {
            EnvelopePurpose.RECORDS -> "records"
            EnvelopePurpose.DOCUMENTS -> "documents"
        }

    private fun jsonEscape(value: String): String {
        val builder = StringBuilder()
        for (character in value) {
            when (character) {
                '"' -> builder.append("\\\"")
                '\\' -> builder.append("\\\\")
                else -> builder.append(character)
            }
        }
        return builder.toString()
    }

    /** Stable key order {vaultId, purpose, schemaVersion} -- must match envelope.ts's `canonicalAad` exactly. */
    private fun canonicalAad(aad: EnvelopeAad): ByteArray {
        val json =
            "{\"vaultId\":\"${jsonEscape(aad.vaultId)}\",\"purpose\":\"${purposeValue(aad.purpose)}\"," +
                "\"schemaVersion\":${aad.schemaVersion}}"
        return json.toByteArray(StandardCharsets.UTF_8)
    }

    fun encrypt(plaintext: ByteArray, key: ByteArray, aad: EnvelopeAad): EncryptedEnvelope {
        val iv = ByteArray(IV_LENGTH_BYTES)
        random.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        cipher.updateAAD(canonicalAad(aad))
        val ciphertext = cipher.doFinal(plaintext)
        return EncryptedEnvelope(
            iv = Base64.getEncoder().encodeToString(iv),
            ciphertext = Base64.getEncoder().encodeToString(ciphertext),
            aad = aad,
        )
    }

    fun decrypt(envelope: EncryptedEnvelope, key: ByteArray, expectedAad: EnvelopeAad): ByteArray {
        if (envelope.aad != expectedAad) {
            throw EnvelopeException("envelope aad does not match the expected vault/purpose/schemaVersion")
        }
        val iv = Base64.getDecoder().decode(envelope.iv)
        val ciphertext = Base64.getDecoder().decode(envelope.ciphertext)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        cipher.updateAAD(canonicalAad(expectedAad))
        return cipher.doFinal(ciphertext)
    }
}
