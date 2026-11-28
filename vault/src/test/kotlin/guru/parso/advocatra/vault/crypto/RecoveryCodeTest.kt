// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.crypto

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

/** Mirrors packages/crypto/src/recovery.test.ts's structure. */
class RecoveryCodeTest {
    private val alphabet = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toSet()

    @Test
    fun `produces five groups of five Crockford base32 characters hyphen-separated`() {
        val code = RecoveryCode.generate()
        val groups = code.split("-")
        assertEquals(5, groups.size)
        for (group in groups) {
            assertEquals(5, group.length)
            assertTrue(group.all { it in alphabet })
        }
    }

    @Test
    fun `never contains the excluded look-alike letters I L O U`() {
        repeat(20) {
            assertFalse(RecoveryCode.generate().any { it in "ILOU" })
        }
    }

    @Test
    fun `is not deterministic across calls`() {
        assertNotEquals(RecoveryCode.generate(), RecoveryCode.generate())
    }
}
