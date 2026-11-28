// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.crypto

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * HKDF-SHA256 (RFC 5869), hand-assembled from `javax.crypto.Mac` -- the
 * JDK (at Java 17) has no HKDF exposed as a named algorithm. An empty
 * salt and an omitted salt are equivalent for HKDF-SHA256 (both zero-pad
 * to the same HMAC block), matching Web Crypto's explicit `salt: new
 * Uint8Array(0)` -- verified empirically against the real web
 * implementation, not just argued, by CrossPlatformFixtureVectorsTest.kt.
 */
object Hkdf {
    private const val HASH_LENGTH = 32

    fun deriveBits(salt: ByteArray, ikm: ByteArray, info: ByteArray, length: Int): ByteArray {
        val prk = extract(salt, ikm)
        return expand(prk, info, length)
    }

    private fun extract(salt: ByteArray, ikm: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(if (salt.isEmpty()) ByteArray(HASH_LENGTH) else salt, "HmacSHA256"))
        return mac.doFinal(ikm)
    }

    private fun expand(prk: ByteArray, info: ByteArray, length: Int): ByteArray {
        val key = SecretKeySpec(prk, "HmacSHA256")
        val blockCount = (length + HASH_LENGTH - 1) / HASH_LENGTH
        val output = ByteArray(blockCount * HASH_LENGTH)
        var previousT = ByteArray(0)
        for (blockIndex in 1..blockCount) {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(key)
            mac.update(previousT)
            mac.update(info)
            mac.update(blockIndex.toByte())
            previousT = mac.doFinal()
            System.arraycopy(previousT, 0, output, (blockIndex - 1) * HASH_LENGTH, HASH_LENGTH)
        }
        return output.copyOf(length)
    }
}
