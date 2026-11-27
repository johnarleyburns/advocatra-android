// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import org.junit.jupiter.api.Test

class MatterTest {
    private fun base(category: MatterCategory, taxCourtDetails: TaxCourtDetails? = null) = Matter(
        id = "m1",
        taxpayerId = "t1",
        category = category,
        matterType = "Field audit",
        status = MatterStatus.OPEN,
        openedDate = "2027-01-01",
        taxCourtDetails = taxCourtDetails,
    )

    @Test
    fun `accepts a non-Tax-Court matter without details`() {
        val matter = base(MatterCategory.EXAMINATION)
        assertEquals(MatterCategory.EXAMINATION, matter.category)
        assertNull(matter.taxCourtDetails)
    }

    @Test
    fun `rejects a Tax Court matter with no details`() {
        assertFailsWith<CaseValidationException> { base(MatterCategory.TAX_COURT) }
    }

    @Test
    fun `accepts a Tax Court matter with details`() {
        val matter = base(MatterCategory.TAX_COURT, TaxCourtDetails(docketNumber = "12345-27"))
        assertEquals("12345-27", matter.taxCourtDetails?.docketNumber)
        assertEquals("United States Tax Court", matter.taxCourtDetails?.court)
    }
}
