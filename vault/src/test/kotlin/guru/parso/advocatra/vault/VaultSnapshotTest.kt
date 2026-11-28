// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault

import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import org.junit.jupiter.api.Test

class VaultSnapshotTest {
    @Test
    fun `encryptRecords decrypts back to the same plaintext`() {
        val masterKeyMaterial = ByteArray(32)
        SecureRandom().nextBytes(masterKeyMaterial)
        val json = """{"taxpayers":[{"id":"t1"}],"matters":[],"documents":[]}""".toByteArray(StandardCharsets.UTF_8)

        val envelope = VaultSnapshot.encryptRecords(json, masterKeyMaterial, "vault-1")
        val decrypted = VaultSnapshot.decryptRecordsRaw(envelope, masterKeyMaterial, "vault-1")

        assertContentEquals(json, decrypted)
    }

    @Test
    fun `empty vault records json decodes to an all-zero summary`() {
        val summary = VaultRecordsSummary.fromJson(EMPTY_VAULT_RECORDS_JSON)
        assertEquals(VaultRecordsSummary.EMPTY, summary)
    }
}
