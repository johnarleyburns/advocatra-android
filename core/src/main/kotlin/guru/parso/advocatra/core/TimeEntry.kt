// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

/** Mirrors `packages/billing/src/time-entry.ts`. */
@Serializable
data class TimeEntry(
    val id: String,
    val engagementId: String,
    val date: String,
    /** Fractional hours (e.g. 0.25). Not a money type, so a Double is fine here. */
    val durationHours: Double,
    val description: String,
    val billable: Boolean = true,
    /** Integer cents per hour, snapshotted at entry time. */
    val rateAtEntryCentsPerHour: Int,
    val invoiceId: String? = null,
) {
    init {
        if (durationHours <= 0) throw CaseValidationException("durationHours", "must be positive")
        if (description.isEmpty()) throw CaseValidationException("description", "must not be empty")
    }
}

/** Billable amount for one time entry, in integer cents, rounded to the nearest cent. */
fun timeEntryAmountCents(entry: TimeEntry): Int {
    if (!entry.billable) return 0
    return (entry.durationHours * entry.rateAtEntryCentsPerHour).roundToInt()
}
