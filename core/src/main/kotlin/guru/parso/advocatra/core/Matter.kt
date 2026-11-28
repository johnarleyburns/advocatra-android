// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors `packages/case/src/matter.ts`. Tax Court is first-class — see TECHNICAL-DESIGN.md §4. */
@Serializable
enum class MatterCategory {
    @SerialName("examination") EXAMINATION,
    @SerialName("collection") COLLECTION,
    @SerialName("cdp") CDP,
    @SerialName("appeals") APPEALS,
    @SerialName("penalties") PENALTIES,
    @SerialName("innocent-spouse") INNOCENT_SPOUSE,
    @SerialName("employment-tax") EMPLOYMENT_TAX,
    @SerialName("information-reporting") INFORMATION_REPORTING,
    @SerialName("tax-court") TAX_COURT,
    @SerialName("other") OTHER,
}

@Serializable
enum class MatterStatus {
    @SerialName("open") OPEN,
    @SerialName("pending") PENDING,
    @SerialName("closed") CLOSED,
}

@Serializable
data class TaxCourtDetails(
    val court: String = "United States Tax Court",
    val docketNumber: String? = null,
    val petitionDate: String? = null,
    val noticeOfDeficiencyDate: String? = null,
    val petitionDeadline: String? = null,
    val answerDate: String? = null,
    val assignedIrsCounsel: String? = null,
    val discoveryStatus: String? = null,
    val motions: List<String> = emptyList(),
    val trialSession: String? = null,
    val settlementStatus: String? = null,
    val decision: String? = null,
    val appealInfo: String? = null,
)

@Serializable
data class Matter(
    val id: String,
    val taxpayerId: String,
    val category: MatterCategory,
    val matterType: String,
    val status: MatterStatus,
    val taxYears: List<Int> = emptyList(),
    val openedDate: String,
    val closedDate: String? = null,
    val assignedPractitioner: String? = null,
    val notes: String? = null,
    val taxCourtDetails: TaxCourtDetails? = null,
) {
    init {
        if (matterType.isEmpty()) throw CaseValidationException("matterType", "must not be empty")
        if (category == MatterCategory.TAX_COURT && taxCourtDetails == null) {
            throw CaseValidationException("taxCourtDetails", "required when category is TAX_COURT")
        }
    }
}
