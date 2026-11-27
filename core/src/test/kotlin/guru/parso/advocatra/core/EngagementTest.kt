// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Test

class EngagementTest {
    @Test
    fun `accepts a flat engagement with a committed amount`() {
        val engagement = Engagement(
            id = "e1", taxpayerId = "t1", description = "2027 1040, W-2 only",
            pricingType = EngagementPricingType.FLAT, committedAmountCents = 8000,
            status = EngagementStatus.ACCEPTED, createdAt = "2027-01-10",
        )
        assertEquals(8000, engagement.committedAmountCents)
    }

    @Test
    fun `rejects a flat engagement with no committed amount`() {
        assertFailsWith<CaseValidationException> {
            Engagement(
                id = "e1", taxpayerId = "t1", description = "2027 1040, W-2 only",
                pricingType = EngagementPricingType.FLAT,
                status = EngagementStatus.ACCEPTED, createdAt = "2027-01-10",
            )
        }
    }

    @Test
    fun `rejects an hourly engagement with no rate`() {
        assertFailsWith<CaseValidationException> {
            Engagement(
                id = "e1", taxpayerId = "t1", description = "Ongoing representation",
                pricingType = EngagementPricingType.HOURLY,
                status = EngagementStatus.ACCEPTED, createdAt = "2027-01-10",
            )
        }
    }

    @Test
    fun `accepts a retainer engagement with neither field`() {
        val engagement = Engagement(
            id = "e1", taxpayerId = "t1", description = "Ongoing representation",
            pricingType = EngagementPricingType.RETAINER,
            status = EngagementStatus.ACCEPTED, createdAt = "2027-01-10",
        )
        assertEquals(EngagementPricingType.RETAINER, engagement.pricingType)
    }
}
