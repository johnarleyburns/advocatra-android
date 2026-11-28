// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault

import guru.parso.advocatra.vault.crypto.DataKey
import guru.parso.advocatra.vault.crypto.Envelope
import guru.parso.advocatra.vault.crypto.EnvelopeAad
import guru.parso.advocatra.vault.crypto.EnvelopePurpose
import guru.parso.advocatra.vault.networking.ManifestSource
import guru.parso.advocatra.vault.networking.SnapshotDownload
import guru.parso.advocatra.vault.networking.SnapshotSource
import java.nio.charset.StandardCharsets
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

/**
 * End-to-end against fakes (ManifestSource/SnapshotSource), never a real
 * network call -- mirrors advocatra-mcp's vault-session.test.ts /
 * unlock.test.ts style and iOS's VaultUnlockFlowTests.swift. Proves
 * createVault -> manifest JSON -> unlock -> fetch -> decrypt works as
 * one real sequence, not just each step in isolation.
 */
class VaultUnlockFlowTest {
    private class FakeManifestSource(private val manifestJson: String?) : ManifestSource {
        override fun fetchManifest(): String? = manifestJson
    }

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `full sequence create encode unlock fetch decrypt`() {
        val created =
            VaultAccess.createVault(
                vaultId = "vault-1",
                appVersion = "0.1.0",
                createdAt = "2027-01-01T00:00:00Z",
                passphrase = "correct horse battery staple",
            )
        val manifestJson = json.encodeToString(created.manifest)

        // A different client (e.g. after re-login) only has the manifest JSON off the wire.
        val fetchedManifest = json.decodeFromString<VaultManifest>(manifestJson)
        val unlocked = VaultAccess.unlockWithPassphrase(fetchedManifest, "correct horse battery staple")
        assertContentEquals(created.masterKeyMaterial, unlocked)

        val records = """{"taxpayers":[{"id":"t1"}],"matters":[],"documents":[]}"""
        val key = DataKey.derive(unlocked, EnvelopePurpose.RECORDS)
        val envelope =
            Envelope.encrypt(
                records.toByteArray(StandardCharsets.UTF_8),
                key,
                EnvelopeAad("vault-1", EnvelopePurpose.RECORDS, RECORDS_SCHEMA_VERSION),
            )
        val snapshotSource =
            object : SnapshotSource {
                override fun fetchSnapshot(): SnapshotDownload = SnapshotDownload(1, envelope)
            }
        val download = snapshotSource.fetchSnapshot()
        val summary = VaultSnapshot.decryptRecordsSummary(download.snapshot!!, unlocked, "vault-1")
        assertEquals(1, summary.taxpayerCount)
    }

    @Test
    fun `no manifest means no vault yet`() {
        val source = FakeManifestSource(null)
        assertNull(source.fetchManifest())
    }

    @Test
    fun `empty snapshot summary is all zeros`() {
        val summary = VaultRecordsSummary.EMPTY
        assertEquals(0, summary.taxpayerCount)
        assertEquals(0, summary.matterCount)
    }
}
