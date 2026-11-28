// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/** Mirrors `packages/billing/src/fee-schedule.ts`. */
const val MINIMUM_GUARANTEE_DAYS: Int = 30

/** `Instant` as the same ISO-8601 string `z.iso.datetime()` produces/accepts on the TS side. */
object InstantIso8601Serializer : KSerializer<Instant> {
    override val descriptor = PrimitiveSerialDescriptor("Instant", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Instant) {
        encoder.encodeString(value.toString())
    }

    override fun deserialize(decoder: Decoder): Instant = Instant.parse(decoder.decodeString())
}

@Serializable
enum class LineItemPricingType {
    @SerialName("flat") FLAT,
    @SerialName("hourly") HOURLY,
}

@Serializable
data class FeeScheduleLineItem(
    val serviceCode: String,
    val label: String,
    val pricingType: LineItemPricingType,
    /** Integer cents. Never a floating-point number for money. */
    val amountCents: Int,
)

@Serializable
@ConsistentCopyVisibility
data class FeeSchedule private constructor(
    val id: String,
    val title: String,
    val effectiveDate: String,
    @Serializable(with = InstantIso8601Serializer::class)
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
