// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.storage

import guru.parso.advocatra.vault.VaultManifest
import guru.parso.advocatra.vault.crypto.EncryptedEnvelope
import java.io.File
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * The on-device vault -- the authoritative copy, per `advocatra`'s
 * TECHNICAL-DESIGN.md §5 ("Vault lives: on-device, authoritative;
 * optionally also synced to the cloud"). Plain JSON on disk: the
 * manifest's keyEnvelope is already wrapped key material (safe at rest
 * without the passphrase), and the snapshot is already an AES-GCM
 * envelope (ciphertext), so neither needs a second layer of encryption
 * here.
 *
 * `directory` is injected (constructor parameter) so tests use a temp
 * directory; the real Android app passes its own files directory
 * (`Context.filesDir`) -- this module has no Android dependency, so it
 * can't provide that default itself.
 */
class LocalVaultStore(private val directory: File) {
    init {
        directory.mkdirs()
    }

    private val manifestFile get() = File(directory, "manifest.json")
    private val snapshotFile get() = File(directory, "snapshot.json")
    private val json = Json { ignoreUnknownKeys = true }

    fun loadManifest(): VaultManifest? {
        if (!manifestFile.exists()) return null
        return json.decodeFromString<VaultManifest>(manifestFile.readText())
    }

    fun saveManifest(manifest: VaultManifest) {
        manifestFile.writeText(json.encodeToString(manifest))
    }

    fun loadSnapshot(): EncryptedEnvelope? {
        if (!snapshotFile.exists()) return null
        return json.decodeFromString<EncryptedEnvelope>(snapshotFile.readText())
    }

    fun saveSnapshot(envelope: EncryptedEnvelope) {
        snapshotFile.writeText(json.encodeToString(envelope))
    }
}
