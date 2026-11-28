// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.crypto

import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Test

/** Mirrors packages/crypto/src/envelope.test.ts's structure. */
class EnvelopeTest {
    private fun randomKey(): ByteArray {
        val key = ByteArray(32)
        SecureRandom().nextBytes(key)
        return key
    }

    @Test
    fun `decrypts what it encrypted`() {
        val key = randomKey()
        val aad = EnvelopeAad("vault-1", EnvelopePurpose.RECORDS, 1)
        val plaintext = "hello vault".toByteArray(StandardCharsets.UTF_8)
        val envelope = Envelope.encrypt(plaintext, key, aad)
        val decrypted = Envelope.decrypt(envelope, key, aad)
        assertContentEquals(plaintext, decrypted)
    }

    @Test
    fun `rejects a mismatched aad`() {
        val key = randomKey()
        val envelope =
            Envelope.encrypt(
                "hello".toByteArray(StandardCharsets.UTF_8),
                key,
                EnvelopeAad("vault-1", EnvelopePurpose.RECORDS, 1),
            )
        assertFailsWith<EnvelopeException> {
            Envelope.decrypt(envelope, key, EnvelopeAad("vault-2", EnvelopePurpose.RECORDS, 1))
        }
    }

    @Test
    fun `rejects the wrong key`() {
        val envelope =
            Envelope.encrypt(
                "hello".toByteArray(StandardCharsets.UTF_8),
                randomKey(),
                EnvelopeAad("vault-1", EnvelopePurpose.RECORDS, 1),
            )
        assertFailsWith<Exception> {
            Envelope.decrypt(envelope, randomKey(), EnvelopeAad("vault-1", EnvelopePurpose.RECORDS, 1))
        }
    }
}
