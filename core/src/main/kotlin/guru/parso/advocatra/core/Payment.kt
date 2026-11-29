// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors `packages/billing/src/payment.ts`. */
@Serializable
enum class PaymentMethod {
    @SerialName("check") CHECK,
    @SerialName("ach") ACH,
    @SerialName("card") CARD,
    @SerialName("cash") CASH,
    @SerialName("retainer-draw") RETAINER_DRAW,
}

@Serializable
data class Payment(
    val id: String,
    val invoiceId: String,
    val date: String,
    val amountCents: Int,
    val method: PaymentMethod,
    val reference: String? = null,
)

/** Total paid toward one invoice, in integer cents. Supports partial payments. */
fun invoiceAmountPaidCents(invoice: Invoice, payments: List<Payment>): Int =
    payments.filter { it.invoiceId == invoice.id }.sumOf { it.amountCents }

/** Remaining balance on an invoice, in integer cents, floored at zero. */
fun invoiceAmountOutstandingCents(invoice: Invoice, payments: List<Payment>): Int =
    (invoiceSubtotalCents(invoice) - invoiceAmountPaidCents(invoice, payments)).coerceAtLeast(0)
