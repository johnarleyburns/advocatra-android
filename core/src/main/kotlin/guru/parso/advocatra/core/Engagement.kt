// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors `packages/billing/src/engagement.ts`. */
@Serializable
enum class EngagementPricingType {
    @SerialName("flat") FLAT,
    @SerialName("hourly") HOURLY,
    @SerialName("retainer") RETAINER,
}

@Serializable
enum class EngagementStatus {
    @SerialName("proposed") PROPOSED,
    @SerialName("accepted") ACCEPTED,
    @SerialName("active") ACTIVE,
    @SerialName("completed") COMPLETED,
    @SerialName("cancelled") CANCELLED,
}

@Serializable
data class Engagement(
    val id: String,
    val taxpayerId: String,
    val matterId: String? = null,
    val taxYear: Int? = null,
    val description: String,
    val pricingType: EngagementPricingType,
    /** Integer cents. Required when [pricingType] is FLAT. */
    val committedAmountCents: Int? = null,
    /** Integer cents per hour. Required when [pricingType] is HOURLY. */
    val hourlyRateCentsPerHour: Int? = null,
    val quotedFromFeeScheduleId: String? = null,
    val quotedFromLineItemId: String? = null,
    val customQuoteReason: String? = null,
    val status: EngagementStatus,
    val createdAt: String,
    val acceptedAt: String? = null,
) {
    init {
        if (description.isEmpty()) throw CaseValidationException("description", "must not be empty")
        if (pricingType == EngagementPricingType.FLAT && committedAmountCents == null) {
            throw CaseValidationException("committedAmountCents", "required when pricingType is FLAT")
        }
        if (pricingType == EngagementPricingType.HOURLY && hourlyRateCentsPerHour == null) {
            throw CaseValidationException("hourlyRateCentsPerHour", "required when pricingType is HOURLY")
        }
    }
}
