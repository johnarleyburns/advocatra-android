// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault

import guru.parso.advocatra.vault.crypto.DataKey
import guru.parso.advocatra.vault.crypto.EncryptedEnvelope
import guru.parso.advocatra.vault.crypto.Envelope
import guru.parso.advocatra.vault.crypto.EnvelopeAad
import guru.parso.advocatra.vault.crypto.EnvelopePurpose
import java.nio.charset.StandardCharsets

/** Must match RECORDS_SCHEMA_VERSION in packages/vault/src/snapshot.ts. */
const val RECORDS_SCHEMA_VERSION = 1

/** Mirrors packages/vault/src/records.ts's emptyVaultRecords() JSON shape exactly. */
const val EMPTY_VAULT_RECORDS_JSON =
    """{"taxpayers":[],"matters":[],"documents":[],"correspondence":[],"tasks":[],""" +
        """"activity":[],"billing":{"feeSchedules":[],"engagements":[],"timeEntries":[],""" +
        """"retainers":[],"invoices":[],"payments":[]}}"""

/**
 * Mirrors `packages/vault/src/snapshot.ts`'s `decryptVaultSnapshot`/
 * `encryptVaultSnapshot`: derive the "records" purpose data key from the
 * master key, and encrypt/decrypt the whole-vault records envelope.
 */
object VaultSnapshot {
    fun decryptRecordsSummary(
        envelope: EncryptedEnvelope,
        masterKeyMaterial: ByteArray,
        vaultId: String,
    ): VaultRecordsSummary {
        val plaintext = decryptRecordsRaw(envelope, masterKeyMaterial, vaultId)
        return VaultRecordsSummary.fromJson(String(plaintext, StandardCharsets.UTF_8))
    }

    /**
     * The raw decrypted records JSON -- mirrors decryptVaultSnapshot before
     * its VaultRecordsSchema.parse() step (no typed case-model decode on
     * this platform yet).
     */
    fun decryptRecordsRaw(
        envelope: EncryptedEnvelope,
        masterKeyMaterial: ByteArray,
        vaultId: String,
    ): ByteArray {
        val key = DataKey.derive(masterKeyMaterial, EnvelopePurpose.RECORDS)
        val expectedAad = EnvelopeAad(vaultId, EnvelopePurpose.RECORDS, RECORDS_SCHEMA_VERSION)
        return Envelope.decrypt(envelope, key, expectedAad)
    }

    /**
     * Mirrors encryptVaultSnapshot: encrypt arbitrary records JSON bytes
     * under the "records" purpose key, bound to vaultId.
     */
    fun encryptRecords(
        json: ByteArray,
        masterKeyMaterial: ByteArray,
        vaultId: String,
    ): EncryptedEnvelope {
        val key = DataKey.derive(masterKeyMaterial, EnvelopePurpose.RECORDS)
        val aad = EnvelopeAad(vaultId, EnvelopePurpose.RECORDS, RECORDS_SCHEMA_VERSION)
        return Envelope.encrypt(json, key, aad)
    }
}
