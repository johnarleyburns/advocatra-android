// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault

import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

/** Mirrors packages/vault/src/vault-access.test.ts's structure. */
class VaultAccessTest {
    private fun makeVault(passphrase: String = "correct horse battery staple"): CreateVaultResult =
        VaultAccess.createVault(
            vaultId = "vault-1",
            appVersion = "0.1.0",
            createdAt = "2027-01-01T00:00:00Z",
            passphrase = passphrase,
        )

    @Test
    fun `manifest key envelope round-trips via the passphrase`() {
        val result = makeVault()
        val unlocked = VaultAccess.unlockWithPassphrase(result.manifest, "correct horse battery staple")
        assertContentEquals(result.masterKeyMaterial, unlocked)
    }

    @Test
    fun `the same master key also unlocks via the recovery code`() {
        val result = makeVault()
        val unlocked = VaultAccess.unlockWithRecoveryCode(result.manifest, result.recoveryCode)
        assertContentEquals(result.masterKeyMaterial, unlocked)
    }

    @Test
    fun `generates a fresh recovery code and master key on every call`() {
        val a = makeVault()
        val b = makeVault()
        assertNotEquals(a.recoveryCode, b.recoveryCode)
        assertFalse(a.masterKeyMaterial.contentEquals(b.masterKeyMaterial))
    }

    @Test
    fun `carries the vaultId and defaults into the manifest`() {
        val result = makeVault()
        assertTrue(result.manifest.vaultId == "vault-1")
        assertTrue(result.manifest.keyEnvelope.passphrase.kdf == "PBKDF2-SHA256")
        assertTrue(result.manifest.keyEnvelope.passphrase.iterations == VaultAccess.DEFAULT_PBKDF2_ITERATIONS)
    }

    @Test
    fun `rejects the wrong passphrase`() {
        val result = makeVault()
        assertFailsWith<VaultUnlockException> {
            VaultAccess.unlockWithPassphrase(result.manifest, "wrong passphrase entirely")
        }
    }

    @Test
    fun `rejects a different recovery code`() {
        val result = makeVault()
        assertFailsWith<VaultUnlockException> {
            VaultAccess.unlockWithRecoveryCode(result.manifest, "0000-0000-0000-0000-0000")
        }
    }

    @Test
    fun `losing the passphrase does not affect recovery-code unlock`() {
        val result = makeVault()
        val unlocked = VaultAccess.unlockWithRecoveryCode(result.manifest, result.recoveryCode)
        assertContentEquals(result.masterKeyMaterial, unlocked)
    }
}
