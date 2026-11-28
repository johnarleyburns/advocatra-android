// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault.networking

import kotlin.test.assertEquals
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

class EditingLeaseTest {
    @Test
    fun `round-trips through json`() {
        val json = Json { ignoreUnknownKeys = true }
        val lease =
            EditingLease(
                vaultId = "vault-1",
                deviceId = "device-1",
                acquiredAt = "2027-01-01T00:00:00Z",
                expiresAt = "2027-01-01T00:05:00Z",
            )
        val encoded = json.encodeToString(lease)
        assertEquals(lease, json.decodeFromString<EditingLease>(encoded))
    }
}
