// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class CaseTaskTest {
    private fun dateInstant(date: String): Instant =
        LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant()

    @Test
    fun `not overdue with no due date`() {
        val task = CaseTask(id = "k1", matterId = "m1", title = "Call client", status = CaseTaskStatus.OPEN)
        assertFalse(isTaskOverdue(task, Instant.now()))
    }

    @Test
    fun `not overdue when done`() {
        val task = CaseTask(
            id = "k1", matterId = "m1", title = "Call client",
            dueDate = "2027-01-01", status = CaseTaskStatus.DONE,
        )
        assertFalse(isTaskOverdue(task, Instant.now()))
    }

    @Test
    fun `overdue when open and past due`() {
        val task = CaseTask(
            id = "k1", matterId = "m1", title = "Call client",
            dueDate = "2027-01-01", status = CaseTaskStatus.OPEN,
        )
        assertTrue(isTaskOverdue(task, dateInstant("2027-06-01")))
    }

    @Test
    fun `not overdue when open and before due`() {
        val task = CaseTask(
            id = "k1", matterId = "m1", title = "Call client",
            dueDate = "2027-12-01", status = CaseTaskStatus.OPEN,
        )
        assertFalse(isTaskOverdue(task, dateInstant("2027-06-01")))
    }
}
