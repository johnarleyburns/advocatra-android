// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlinx.serialization.Serializable

/** Mirrors `packages/billing/src/retainer.ts`. */
@Serializable
data class RetainerDeposit(
    val date: String,
    val amountCents: Int,
    val paymentId: String? = null,
)

@Serializable
data class RetainerDraw(
    val date: String,
    val amountCents: Int,
    val invoiceId: String? = null,
    val description: String? = null,
)

@Serializable
data class Retainer(
    val id: String,
    val taxpayerId: String,
    val engagementId: String? = null,
    val initialAmountCents: Int,
    val currentBalanceCents: Int,
    val replenishmentThresholdCents: Int? = null,
    val deposits: List<RetainerDeposit> = emptyList(),
    val draws: List<RetainerDraw> = emptyList(),
)

/** Recompute the balance from history, independent of the stored [Retainer.currentBalanceCents]. */
fun computeRetainerBalance(retainer: Retainer): Int {
    val deposited = retainer.deposits.sumOf { it.amountCents }
    val drawn = retainer.draws.sumOf { it.amountCents }
    return retainer.initialAmountCents + deposited - drawn
}

/** Whether the retainer balance is at or below its replenishment threshold. */
fun retainerNeedsReplenishment(retainer: Retainer): Boolean {
    val threshold = retainer.replenishmentThresholdCents ?: return false
    return retainer.currentBalanceCents <= threshold
}
