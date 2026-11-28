// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.crypto

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * PBKDF2-HMAC-SHA256 (RFC 8018), hand-assembled from `javax.crypto.Mac`
 * rather than `PBEKeySpec`/`SecretKeyFactory` -- the JCE's PBE key specs
 * take a `char[]` and have historically inconsistent password-to-bytes
 * encoding across providers, which would risk silently diverging from
 * Web Crypto's/CryptoKit's literal-UTF-8-bytes treatment of the
 * passphrase. Mirrors `packages/crypto`'s use of Web Crypto's native
 * PBKDF2 (`deriveKeyEncryptionKey` in `passphrase-kdf.ts`) and iOS's
 * equally hand-rolled `PBKDF2.swift`; verified byte-identical against
 * the real web implementation, not just internally consistent -- see
 * CrossPlatformFixtureVectorsTest.kt.
 */
object Pbkdf2 {
    private const val HASH_LENGTH = 32 // SHA-256 digest size

    fun deriveBits(password: ByteArray, salt: ByteArray, iterations: Int, byteCount: Int): ByteArray {
        val key = SecretKeySpec(password, "HmacSHA256")
        val blockCount = (byteCount + HASH_LENGTH - 1) / HASH_LENGTH
        val output = ByteArray(blockCount * HASH_LENGTH)

        for (blockIndex in 1..blockCount) {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(key)
            mac.update(salt)
            mac.update(blockIndexBigEndian(blockIndex))
            var u = mac.doFinal()
            val blockResult = u.copyOf()
            for (i in 1 until iterations) {
                val roundMac = Mac.getInstance("HmacSHA256")
                roundMac.init(key)
                u = roundMac.doFinal(u)
                for (j in blockResult.indices) {
                    blockResult[j] = (blockResult[j].toInt() xor u[j].toInt()).toByte()
                }
            }
            System.arraycopy(blockResult, 0, output, (blockIndex - 1) * HASH_LENGTH, HASH_LENGTH)
        }
        return output.copyOf(byteCount)
    }

    private fun blockIndexBigEndian(blockIndex: Int): ByteArray =
        byteArrayOf(
            (blockIndex ushr 24).toByte(),
            (blockIndex ushr 16).toByte(),
            (blockIndex ushr 8).toByte(),
            blockIndex.toByte(),
        )
}
