// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import java.time.Instant
import java.time.temporal.ChronoUnit

/** Mirrors `packages/billing/src/fee-schedule.ts`. */
const val MINIMUM_GUARANTEE_DAYS: Int = 30

enum class LineItemPricingType {
    FLAT,
    HOURLY,
}

data class FeeScheduleLineItem(
    val serviceCode: String,
    val label: String,
    val pricingType: LineItemPricingType,
    /** Integer cents. Never a floating-point number for money. */
    val amountCents: Int,
)

@ConsistentCopyVisibility
data class FeeSchedule private constructor(
    val id: String,
    val title: String,
    val effectiveDate: String,
    val publishedAt: Instant,
    /** Minimum days this schedule must be honored once published. Defaults to 30. */
    val guaranteeDays: Int,
    val supersedesId: String?,
    val lineItems: List<FeeScheduleLineItem>,
) {
    companion object {
        /**
         * Create a validated FeeSchedule. Refuses [guaranteeDays] below
         * [MINIMUM_GUARANTEE_DAYS] unless the caller supplies an explicit
         * [overrideReason], which the caller is responsible for persisting
         * alongside the schedule as part of the audit trail.
         */
        fun create(
            id: String,
            title: String,
            effectiveDate: String,
            publishedAt: Instant,
            guaranteeDays: Int = MINIMUM_GUARANTEE_DAYS,
            supersedesId: String? = null,
            lineItems: List<FeeScheduleLineItem>,
            overrideReason: String? = null,
        ): FeeSchedule {
            if (title.isEmpty()) throw CaseValidationException("title", "must not be empty")
            if (lineItems.isEmpty()) throw CaseValidationException("lineItems", "must have at least one item")
            if (guaranteeDays < MINIMUM_GUARANTEE_DAYS && overrideReason == null) {
                throw CaseValidationException(
                    "guaranteeDays",
                    "below $MINIMUM_GUARANTEE_DAYS requires an explicit, recorded overrideReason",
                )
            }
            return FeeSchedule(id, title, effectiveDate, publishedAt, guaranteeDays, supersedesId, lineItems)
        }
    }
}

/** The instant this schedule must be honored through. */
fun feeScheduleHonorUntil(schedule: FeeSchedule): Instant =
    schedule.publishedAt.plus(schedule.guaranteeDays.toLong(), ChronoUnit.DAYS)

/** Whether this schedule may be superseded by a new one at time [now]. */
fun canSupersedeFeeSchedule(schedule: FeeSchedule, now: Instant): Boolean =
    !now.isBefore(feeScheduleHonorUntil(schedule))
