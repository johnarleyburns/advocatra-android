// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault

import guru.parso.advocatra.core.Matter
import guru.parso.advocatra.core.MatterCategory
import guru.parso.advocatra.core.MatterStatus
import guru.parso.advocatra.core.Taxpayer
import guru.parso.advocatra.core.TaxpayerType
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

    @Test
    fun `EMPTY_VAULT_RECORDS_JSON decodes into a VaultRecords with every list empty`() {
        val records = VaultSnapshot.decryptRecords(
            VaultSnapshot.encryptRecords(
                EMPTY_VAULT_RECORDS_JSON.toByteArray(StandardCharsets.UTF_8),
                ByteArray(32),
                "vault-1",
            ),
            ByteArray(32),
            "vault-1",
        )
        assertEquals(VaultRecords(), records)
    }

    @Test
    fun `typed encryptRecords and decryptRecords round-trip a VaultRecords with real data`() {
        val masterKeyMaterial = ByteArray(32)
        SecureRandom().nextBytes(masterKeyMaterial)
        val records = VaultRecords(
            taxpayers = listOf(
                Taxpayer(id = "t1", type = TaxpayerType.INDIVIDUAL, name = "Jane Doe"),
            ),
            matters = listOf(
                Matter(
                    id = "m1",
                    taxpayerId = "t1",
                    category = MatterCategory.EXAMINATION,
                    matterType = "1040 audit",
                    status = MatterStatus.OPEN,
                    openedDate = "2027-01-01",
                ),
            ),
        )

        val envelope = VaultSnapshot.encryptRecords(records, masterKeyMaterial, "vault-1")
        val decrypted = VaultSnapshot.decryptRecords(envelope, masterKeyMaterial, "vault-1")

        assertEquals(records, decrypted)
    }
}
