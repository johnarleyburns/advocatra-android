// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vaultflow

import guru.parso.advocatra.vault.storage.LocalVaultStore
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

/** In-memory fake -- the real KeystoreVaultKeyStorage needs a real Android Keystore, untestable here. */
private class FakeVaultKeyStorage : VaultKeyStorage {
    private var stored: ByteArray? = null

    override fun load(): ByteArray? = stored

    override fun save(masterKeyMaterial: ByteArray) {
        stored = masterKeyMaterial
    }

    override fun clear() {
        stored = null
    }
}

class VaultViewModelTest {
    private fun newStore() = LocalVaultStore(Files.createTempDirectory("vault-viewmodel-test").toFile())

    @Test
    fun `bootstrap with no manifest goes to createVault`() {
        val model = VaultViewModel(newStore(), FakeVaultKeyStorage())
        model.bootstrap()
        assertEquals(VaultStage.CreateVault, model.stage.value)
    }

    @Test
    fun `creating a vault shows the recovery code, then connects, and stores the key`() {
        val keyStorage = FakeVaultKeyStorage()
        val model = VaultViewModel(newStore(), keyStorage, now = { "2027-01-01T00:00:00Z" })

        model.createVault("correct horse battery staple")
        val shown = assertIs<VaultStage.ShowRecoveryCode>(model.stage.value)
        assertTrue(shown.recoveryCode.isNotBlank())

        model.acknowledgeRecoveryCode()
        val connected = assertIs<VaultStage.Connected>(model.stage.value)
        assertEquals(0, connected.records.taxpayers.size)
        assertTrue(keyStorage.load() != null)
    }

    @Test
    fun `a relaunch after vault creation is locked but reports a stored key`() {
        val store = newStore()
        val keyStorage = FakeVaultKeyStorage()
        VaultViewModel(store, keyStorage, now = { "2027-01-01T00:00:00Z" }).createVault("correct horse battery staple")

        val relaunched = VaultViewModel(store, keyStorage)
        relaunched.bootstrap()

        assertEquals(VaultStage.Locked(hasStoredKey = true), relaunched.stage.value)
    }

    @Test
    fun `unlockWithStoredKey connects using the key the UI already biometric-gated`() {
        val store = newStore()
        val keyStorage = FakeVaultKeyStorage()
        VaultViewModel(store, keyStorage, now = { "2027-01-01T00:00:00Z" }).createVault("correct horse battery staple")

        val relaunched = VaultViewModel(store, keyStorage)
        relaunched.bootstrap()
        val unlocked = relaunched.unlockWithStoredKey()

        assertTrue(unlocked)
        assertIs<VaultStage.Connected>(relaunched.stage.value)
    }

    @Test
    fun `an incorrect passphrase sets an error message and does not advance the stage`() {
        val store = newStore()
        VaultViewModel(store, FakeVaultKeyStorage(), now = { "2027-01-01T00:00:00Z" })
            .createVault("correct horse battery staple")

        val relaunched = VaultViewModel(store, FakeVaultKeyStorage())
        relaunched.bootstrap()
        relaunched.unlockWithPassphrase("wrong passphrase")

        assertEquals("Incorrect passphrase.", relaunched.errorMessage.value)
        assertEquals(VaultStage.Locked(hasStoredKey = false), relaunched.stage.value)
    }

    @Test
    fun `an incorrect recovery code sets an error message`() {
        val store = newStore()
        VaultViewModel(store, FakeVaultKeyStorage(), now = { "2027-01-01T00:00:00Z" })
            .createVault("correct horse battery staple")

        val relaunched = VaultViewModel(store, FakeVaultKeyStorage())
        relaunched.bootstrap()
        relaunched.unlockWithRecoveryCode("WRONG-CODE")

        assertEquals("Incorrect recovery code.", relaunched.errorMessage.value)
    }

    @Test
    fun `unlockWithStoredKey returns false when nothing is stored`() {
        val model = VaultViewModel(newStore(), FakeVaultKeyStorage())
        model.bootstrap()
        assertNull(model.errorMessage.value)
        assertEquals(false, model.unlockWithStoredKey())
    }
}
