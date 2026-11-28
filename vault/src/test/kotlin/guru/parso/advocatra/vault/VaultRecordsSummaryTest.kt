// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault

import kotlin.test.assertEquals
import org.junit.jupiter.api.Test

class VaultRecordsSummaryTest {
    @Test
    fun `counts each top-level array independently of its element shape`() {
        val json =
            """
            {
              "taxpayers": [{"id":"t1","name":"Jane"},{"id":"t2","name":"Bob"}],
              "matters": [{"id":"m1"}],
              "documents": [],
              "correspondence": [{"id":"c1"},{"id":"c2"},{"id":"c3"}],
              "tasks": [{"id":"k1"}],
              "activity": [{"id":"a1"},{"id":"a2"}],
              "billing": {"feeSchedules":[],"engagements":[],"timeEntries":[],"retainers":[],"invoices":[],"payments":[]}
            }
            """.trimIndent()
        val summary = VaultRecordsSummary.fromJson(json)
        assertEquals(2, summary.taxpayerCount)
        assertEquals(1, summary.matterCount)
        assertEquals(0, summary.documentCount)
        assertEquals(3, summary.correspondenceCount)
        assertEquals(1, summary.taskCount)
        assertEquals(2, summary.activityCount)
    }

    @Test
    fun `defaults every count to zero when keys are absent`() {
        val summary = VaultRecordsSummary.fromJson("{}")
        assertEquals(VaultRecordsSummary.EMPTY, summary)
    }
}
