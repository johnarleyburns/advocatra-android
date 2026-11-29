// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors `packages/billing/src/invoice.ts`. */
@Serializable
enum class InvoiceStatus {
    @SerialName("draft") DRAFT,
    @SerialName("sent") SENT,
    @SerialName("partially_paid") PARTIALLY_PAID,
    @SerialName("paid") PAID,
    @SerialName("overdue") OVERDUE,
    @SerialName("void") VOID,
}

@Serializable
data class InvoiceLineItem(
    val description: String,
    val quantity: Double,
    val rateCents: Int,
    val amountCents: Int,
    val sourceTimeEntryIds: List<String> = emptyList(),
    val engagementId: String? = null,
)

@Serializable
data class Invoice(
    val id: String,
    val taxpayerId: String,
    val engagementIds: List<String>,
    val invoiceNumber: Int,
    val issueDate: String,
    val dueDate: String,
    val lineItems: List<InvoiceLineItem>,
    val status: InvoiceStatus,
) {
    init {
        if (engagementIds.isEmpty()) throw CaseValidationException("engagementIds", "must have at least one id")
        if (lineItems.isEmpty()) throw CaseValidationException("lineItems", "must have at least one item")
    }
}

/** Sum of an invoice's line items, in integer cents. */
fun invoiceSubtotalCents(invoice: Invoice): Int = invoice.lineItems.sumOf { it.amountCents }
