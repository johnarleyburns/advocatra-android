// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.storage

import guru.parso.advocatra.vault.VaultAccess
import guru.parso.advocatra.vault.crypto.EncryptedEnvelope
import guru.parso.advocatra.vault.crypto.EnvelopeAad
import guru.parso.advocatra.vault.crypto.EnvelopePurpose
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class LocalVaultStoreTest {
    private fun makeStore(): LocalVaultStore = LocalVaultStore(Files.createTempDirectory("vault-test").toFile())

    @Test
    fun `manifest is null when nothing has been saved`() {
        assertNull(makeStore().loadManifest())
    }

    @Test
    fun `manifest round-trips`() {
        val store = makeStore()
        val created =
            VaultAccess.createVault(
                vaultId = "local-1",
                appVersion = "0.1.0",
                createdAt = "2027-01-01T00:00:00Z",
                passphrase = "correct horse battery staple",
            )
        store.saveManifest(created.manifest)
        assertEquals(created.manifest, store.loadManifest())
    }

    @Test
    fun `saving a manifest twice replaces it wholesale`() {
        val store = makeStore()
        val first =
            VaultAccess.createVault(
                vaultId = "local-1",
                appVersion = "0.1.0",
                createdAt = "2027-01-01T00:00:00Z",
                passphrase = "first passphrase",
            )
        val second =
            VaultAccess.createVault(
                vaultId = "local-2",
                appVersion = "0.1.0",
                createdAt = "2027-01-02T00:00:00Z",
                passphrase = "second passphrase",
            )
        store.saveManifest(first.manifest)
        store.saveManifest(second.manifest)
        assertEquals(second.manifest, store.loadManifest())
    }

    @Test
    fun `snapshot is null when nothing has been saved`() {
        assertNull(makeStore().loadSnapshot())
    }

    @Test
    fun `snapshot round-trips`() {
        val store = makeStore()
        val envelope =
            EncryptedEnvelope(
                iv = "AAAAAAAAAAAAAAAA",
                ciphertext = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA",
                aad = EnvelopeAad("local-1", EnvelopePurpose.RECORDS, 1),
            )
        store.saveSnapshot(envelope)
        assertEquals(envelope, store.loadSnapshot())
    }

    @Test
    fun `two stores with different directories do not see each others data`() {
        val storeA = makeStore()
        val storeB = makeStore()
        val created =
            VaultAccess.createVault(
                vaultId = "local-1",
                appVersion = "0.1.0",
                createdAt = "2027-01-01T00:00:00Z",
                passphrase = "correct horse battery staple",
            )
        storeA.saveManifest(created.manifest)
        assertNull(storeB.loadManifest())
    }

    @Test
    fun `device id is stable across calls`() {
        val store = makeStore()
        val first = store.deviceId()
        val second = store.deviceId()
        assertEquals(first, second)
        assertTrue(first.isNotEmpty())
    }

    @Test
    fun `device id differs between stores`() {
        assertFalse(makeStore().deviceId() == makeStore().deviceId())
    }
}
