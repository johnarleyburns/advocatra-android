// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault

import kotlinx.serialization.Serializable

/**
 * Mirrors `packages/vault/src/manifest.ts`'s `VaultManifestSchema`/
 * `KeyEnvelopeSchema` field-for-field, so the JSON this produces is
 * interchangeable with the web client's (and any other platform's).
 */
@Serializable
data class PassphraseKeyEnvelope(
    val kdf: String,
    val iterations: Int,
    val saltBase64: String,
    val wrappedMasterKeyBase64: String,
)

@Serializable
data class RecoveryKeyEnvelope(
    val wrappedMasterKeyBase64: String,
)

/**
 * The vault master key, wrapped two independent ways -- either secret
 * alone unlocks the vault; losing both makes it permanently
 * unrecoverable, by design.
 */
@Serializable
data class KeyEnvelope(
    val version: Int,
    val passphrase: PassphraseKeyEnvelope,
    val recovery: RecoveryKeyEnvelope,
)

@Serializable
data class VaultManifest(
    val formatVersion: Int = 1,
    val vaultId: String,
    val appVersion: String,
    val schemaVersion: Int = 1,
    val encryptionAlgorithm: String = "AES-256-GCM",
    val createdAt: String,
    val keyEnvelope: KeyEnvelope,
    /** Absent for a vault that has never been synced to the cloud. */
    val lastSyncedRevision: Int? = null,
)
