// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

/** Mirrors `packages/case/src/correspondence.ts`. */
enum class CorrespondenceDirection {
    INBOUND,
    OUTBOUND,
}

enum class CorrespondenceMethod {
    MAIL,
    FAX,
    EFAX,
    PORTAL,
    PHONE,
    EMAIL,
}

data class Correspondence(
    val id: String,
    val matterId: String,
    val direction: CorrespondenceDirection,
    val method: CorrespondenceMethod,
    val date: String,
    val summary: String,
    val relatedDocumentIds: List<String> = emptyList(),
) {
    init {
        if (summary.isEmpty()) throw CaseValidationException("summary", "must not be empty")
    }
}
