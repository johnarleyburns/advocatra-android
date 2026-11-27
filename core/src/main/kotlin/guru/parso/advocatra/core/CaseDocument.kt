// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

/** Mirrors `packages/case/src/document.ts`. */
enum class CaseDocumentType {
    NOTICE,
    CORRESPONDENCE,
    PLEADING,
    DISCOVERY,
    ORDER,
    FINANCIAL,
    OTHER,
}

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
