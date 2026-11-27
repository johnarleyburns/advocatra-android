// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

/** Mirrors `packages/billing/src/engagement.ts`. */
enum class EngagementPricingType {
    FLAT,
    HOURLY,
    RETAINER,
}

enum class EngagementStatus {
    PROPOSED,
    ACCEPTED,
    ACTIVE,
    COMPLETED,
    CANCELLED,
}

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
