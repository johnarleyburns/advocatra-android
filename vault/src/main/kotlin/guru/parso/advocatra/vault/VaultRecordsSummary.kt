// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray

/**
 * Deliberately minimal: just enough to count what's in a decrypted
 * snapshot and prove the round trip works end to end. Full typed
 * decoding into case-model objects (matching `packages/case`'s schema
 * field-for-field) is separate, larger, not-yet-started work.
 */
data class VaultRecordsSummary(
    val taxpayerCount: Int,
    val matterCount: Int,
    val documentCount: Int,
    val correspondenceCount: Int,
    val taskCount: Int,
    val activityCount: Int,
) {
    companion object {
        val EMPTY = VaultRecordsSummary(0, 0, 0, 0, 0, 0)

        private val json = Json { ignoreUnknownKeys = true }

        fun fromJson(text: String): VaultRecordsSummary {
            val raw = json.decodeFromString<Raw>(text)
            return VaultRecordsSummary(
                taxpayerCount = raw.taxpayers?.size ?: 0,
                matterCount = raw.matters?.size ?: 0,
                documentCount = raw.documents?.size ?: 0,
                correspondenceCount = raw.correspondence?.size ?: 0,
                taskCount = raw.tasks?.size ?: 0,
                activityCount = raw.activity?.size ?: 0,
            )
        }
    }

    /** Any JSON array -- used only to count elements without needing to know their shape. */
    @Serializable
    private data class Raw(
        val taxpayers: JsonArray? = null,
        val matters: JsonArray? = null,
        val documents: JsonArray? = null,
        val correspondence: JsonArray? = null,
        val tasks: JsonArray? = null,
        val activity: JsonArray? = null,
    )
}
