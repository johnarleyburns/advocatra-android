// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class FeeScheduleTest {
    private val published = Instant.parse("2027-01-01T00:00:00Z")
    private val lineItems = listOf(
        FeeScheduleLineItem("1040-W2", "1040, W-2 only", LineItemPricingType.FLAT, 8000),
        FeeScheduleLineItem("1040-SCHC-INVEST", "1040, business + investment", LineItemPricingType.FLAT, 50000),
    )

    @Test
    fun `defaults guaranteeDays to the minimum`() {
        val schedule = FeeSchedule.create(
            id = "fs1", title = "2027 Standard Fee Schedule", effectiveDate = "2027-01-01",
            publishedAt = published, lineItems = lineItems,
        )
        assertEquals(MINIMUM_GUARANTEE_DAYS, schedule.guaranteeDays)
    }

    @Test
    fun `refuses a shorter guarantee without an override reason`() {
        assertFailsWith<CaseValidationException> {
            FeeSchedule.create(
                id = "fs1", title = "2027 Standard Fee Schedule", effectiveDate = "2027-01-01",
                publishedAt = published, guaranteeDays = 7, lineItems = lineItems,
            )
        }
    }

    @Test
    fun `allows a shorter guarantee with an explicit override reason`() {
        val schedule = FeeSchedule.create(
            id = "fs1", title = "2027 Standard Fee Schedule", effectiveDate = "2027-01-01",
            publishedAt = published, guaranteeDays = 7, lineItems = lineItems,
            overrideReason = "counsel-approved exception, see matter #123",
        )
        assertEquals(7, schedule.guaranteeDays)
    }

    @Test
    fun `cannot supersede before the guarantee window elapses`() {
        val schedule = FeeSchedule.create(
            id = "fs1", title = "2027 Standard Fee Schedule", effectiveDate = "2027-01-01",
            publishedAt = published, lineItems = lineItems,
        )
        assertFalse(canSupersedeFeeSchedule(schedule, Instant.parse("2027-01-15T00:00:00Z")))
    }

    @Test
    fun `can supersede once the guarantee window elapses`() {
        val schedule = FeeSchedule.create(
            id = "fs1", title = "2027 Standard Fee Schedule", effectiveDate = "2027-01-01",
            publishedAt = published, lineItems = lineItems,
        )
        assertTrue(canSupersedeFeeSchedule(schedule, feeScheduleHonorUntil(schedule)))
    }
}
