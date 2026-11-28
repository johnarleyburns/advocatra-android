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

/**
 * Mirrors `packages/vault/src/snapshot.ts`'s `decryptVaultSnapshot`:
 * derive the "records" purpose data key from the master key, decrypt
 * the envelope, and decode just enough of the JSON to report record
 * counts.
 */
object VaultSnapshot {
    fun decryptRecordsSummary(
        envelope: EncryptedEnvelope,
        masterKeyMaterial: ByteArray,
        vaultId: String,
    ): VaultRecordsSummary {
        val key = DataKey.derive(masterKeyMaterial, EnvelopePurpose.RECORDS)
        val expectedAad = EnvelopeAad(vaultId, EnvelopePurpose.RECORDS, RECORDS_SCHEMA_VERSION)
        val plaintext = Envelope.decrypt(envelope, key, expectedAad)
        return VaultRecordsSummary.fromJson(String(plaintext, StandardCharsets.UTF_8))
    }
}
