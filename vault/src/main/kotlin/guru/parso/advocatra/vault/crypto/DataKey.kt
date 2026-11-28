// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.crypto

import java.nio.charset.StandardCharsets

/**
 * Mirrors `packages/crypto/src/derive.ts`'s `deriveDataKey`: an
 * HKDF-SHA256 per-purpose AES-256-GCM key, derived from the vault
 * master key with an empty salt and the purpose string as HKDF info.
 */
object DataKey {
    fun derive(masterKeyMaterial: ByteArray, purpose: EnvelopePurpose): ByteArray {
        val info =
            when (purpose) {
                EnvelopePurpose.RECORDS -> "records"
                EnvelopePurpose.DOCUMENTS -> "documents"
            }
        return Hkdf.deriveBits(ByteArray(0), masterKeyMaterial, info.toByteArray(StandardCharsets.UTF_8), 32)
    }
}
