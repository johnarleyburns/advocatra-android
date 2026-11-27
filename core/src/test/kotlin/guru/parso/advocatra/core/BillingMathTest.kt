// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class TimeEntryTest {
    @Test
    fun `bills a fractional hour at the snapshotted rate`() {
        val entry = TimeEntry(
            id = "te1", engagementId = "e1", date = "2027-03-01", durationHours = 0.25,
            description = "Reviewed CP2000 notice", rateAtEntryCentsPerHour = 25000,
        )
        assertEquals(6250, timeEntryAmountCents(entry))
    }

    @Test
    fun `is zero for a non-billable entry`() {
        val entry = TimeEntry(
            id = "te1", engagementId = "e1", date = "2027-03-01", durationHours = 1.0,
            description = "Internal admin", billable = false, rateAtEntryCentsPerHour = 25000,
        )
        assertEquals(0, timeEntryAmountCents(entry))
    }
}

class RetainerTest {
    @Test
    fun `computes balance from history`() {
        val retainer = Retainer(
            id = "r1", taxpayerId = "t1", initialAmountCents = 500000, currentBalanceCents = 350000,
            deposits = listOf(RetainerDeposit(date = "2027-01-01", amountCents = 100000)),
            draws = listOf(RetainerDraw(date = "2027-02-01", amountCents = 250000, description = "Feb invoice")),
        )
        assertEquals(350000, computeRetainerBalance(retainer))
        assertEquals(retainer.currentBalanceCents, computeRetainerBalance(retainer))
    }

    @Test
    fun `needs replenishment below threshold`() {
        val retainer = Retainer(
            id = "r1", taxpayerId = "t1", initialAmountCents = 500000, currentBalanceCents = 10000,
            replenishmentThresholdCents = 50000,
        )
        assertTrue(retainerNeedsReplenishment(retainer))
    }
}

class InvoicePaymentTest {
    private val invoice = Invoice(
        id = "inv1", taxpayerId = "t1", engagementIds = listOf("e1"), invoiceNumber = 1,
        issueDate = "2027-03-01", dueDate = "2027-03-31",
        lineItems = listOf(InvoiceLineItem("2027 1040 flat fee", 1.0, 8000, 8000)),
        status = InvoiceStatus.SENT,
    )

    @Test
    fun `partial payment leaves an outstanding balance`() {
        val payments = listOf(Payment("p1", "inv1", "2027-03-05", 3000, PaymentMethod.CARD))
        assertEquals(3000, invoiceAmountPaidCents(invoice, payments))
        assertEquals(5000, invoiceAmountOutstandingCents(invoice, payments))
    }

    @Test
    fun `outstanding is floored at zero when overpaid`() {
        val payments = listOf(Payment("p1", "inv1", "2027-03-05", 9000, PaymentMethod.CARD))
        assertEquals(0, invoiceAmountOutstandingCents(invoice, payments))
    }
}
