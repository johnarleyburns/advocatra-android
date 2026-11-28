// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vault

import guru.parso.advocatra.core.ActivityLogEntry
import guru.parso.advocatra.core.CaseDocument
import guru.parso.advocatra.core.CaseTask
import guru.parso.advocatra.core.Correspondence
import guru.parso.advocatra.core.Engagement
import guru.parso.advocatra.core.FeeSchedule
import guru.parso.advocatra.core.Invoice
import guru.parso.advocatra.core.Matter
import guru.parso.advocatra.core.Payment
import guru.parso.advocatra.core.Retainer
import guru.parso.advocatra.core.Taxpayer
import guru.parso.advocatra.core.TimeEntry
import kotlinx.serialization.Serializable

/**
 * The full decrypted contents of a vault's "records" snapshot, typed
 * against the real `:core` case/billing classes -- mirrors
 * `packages/vault/src/records.ts`'s `VaultRecordsSchema` field for
 * field, including the nested `billing` sub-object's shape.
 */
@Serializable
data class VaultRecords(
    val taxpayers: List<Taxpayer> = emptyList(),
    val matters: List<Matter> = emptyList(),
    val documents: List<CaseDocument> = emptyList(),
    val correspondence: List<Correspondence> = emptyList(),
    val tasks: List<CaseTask> = emptyList(),
    val activity: List<ActivityLogEntry> = emptyList(),
    val billing: Billing = Billing(),
) {
    @Serializable
    data class Billing(
        val feeSchedules: List<FeeSchedule> = emptyList(),
        val engagements: List<Engagement> = emptyList(),
        val timeEntries: List<TimeEntry> = emptyList(),
        val retainers: List<Retainer> = emptyList(),
        val invoices: List<Invoice> = emptyList(),
        val payments: List<Payment> = emptyList(),
    )
}
