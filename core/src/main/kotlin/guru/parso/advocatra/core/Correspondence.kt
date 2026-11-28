// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors `packages/case/src/correspondence.ts`. */
@Serializable
enum class CorrespondenceDirection {
    @SerialName("inbound") INBOUND,
    @SerialName("outbound") OUTBOUND,
}

@Serializable
enum class CorrespondenceMethod {
    @SerialName("mail") MAIL,
    @SerialName("fax") FAX,
    @SerialName("efax") EFAX,
    @SerialName("portal") PORTAL,
    @SerialName("phone") PHONE,
    @SerialName("email") EMAIL,
}

@Serializable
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
