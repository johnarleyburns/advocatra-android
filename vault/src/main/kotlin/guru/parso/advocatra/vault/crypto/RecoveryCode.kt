// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.crypto

import java.security.SecureRandom

/**
 * Crockford base32 recovery code generation and formatting. Ported
 * line-for-line (pure logic, no crypto library involved) from
 * `packages/crypto/src/recovery.ts`.
 *
 * Shown to the user exactly once, at vault creation. Never stored, never
 * uploaded -- losing both this and the passphrase makes the vault
 * permanently unrecoverable, by design.
 */
object RecoveryCode {
    /**
     * Crockford base32's 32-symbol alphabet: digits plus A-Z excluding I,
     * L, O and U (each dropped for looking like another symbol), so a
     * user can transcribe it by hand without guessing.
     */
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private const val GROUP_SIZE = 5
    private const val GROUP_COUNT = 5

    private val random = SecureRandom()

    fun generate(): String {
        val bytes = ByteArray(20)
        random.nextBytes(bytes)
        val raw = encodeBase32(bytes).substring(0, GROUP_SIZE * GROUP_COUNT)
        return raw.chunked(GROUP_SIZE).joinToString("-")
    }

    private fun encodeBase32(bytes: ByteArray): String {
        var bits = 0
        var value = 0
        val output = StringBuilder()
        for (byte in bytes) {
            value = (value shl 8) or (byte.toInt() and 0xff)
            bits += 8
            while (bits >= 5) {
                output.append(ALPHABET[(value ushr (bits - 5)) and 0x1f])
                bits -= 5
            }
        }
        if (bits > 0) {
            output.append(ALPHABET[(value shl (5 - bits)) and 0x1f])
        }
        return output.toString()
    }
}
