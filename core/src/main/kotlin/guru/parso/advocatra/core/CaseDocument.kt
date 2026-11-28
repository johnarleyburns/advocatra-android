// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors `packages/case/src/document.ts`. */
@Serializable
enum class CaseDocumentType {
    @SerialName("notice") NOTICE,
    @SerialName("correspondence") CORRESPONDENCE,
    @SerialName("pleading") PLEADING,
    @SerialName("discovery") DISCOVERY,
    @SerialName("order") ORDER,
    @SerialName("financial") FINANCIAL,
    @SerialName("other") OTHER,
}

@Serializable
data class CaseDocument(
    val id: String,
    val taxpayerId: String,
    val matterId: String,
    val type: CaseDocumentType,
    val taxYear: Int? = null,
    val description: String,
    /** Reference to the encrypted object; never the plaintext bytes. */
    val encryptedObjectRef: String,
    val uploadedAt: String,
)
