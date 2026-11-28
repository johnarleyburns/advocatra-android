// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.crypto

import java.security.SecureRandom
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import org.junit.jupiter.api.Test

class VaultKeyTest {
    private fun randomKey(): ByteArray {
        val key = ByteArray(32)
        SecureRandom().nextBytes(key)
        return key
    }

    @Test
    fun `unwraps what it wrapped`() {
        val kek = randomKey()
        val material = VaultKey.generateMasterKeyMaterial()
        val wrapped = VaultKey.wrap(material, kek)
        val unwrapped = VaultKey.unwrap(wrapped, kek)
        assertContentEquals(material, unwrapped)
    }

    @Test
    fun `a different kek cannot unwrap`() {
        val material = VaultKey.generateMasterKeyMaterial()
        val wrapped = VaultKey.wrap(material, randomKey())
        assertFailsWith<Exception> {
            VaultKey.unwrap(wrapped, randomKey())
        }
    }

    @Test
    fun `generates distinct master keys every call`() {
        assertFalse(VaultKey.generateMasterKeyMaterial().contentEquals(VaultKey.generateMasterKeyMaterial()))
    }
}
