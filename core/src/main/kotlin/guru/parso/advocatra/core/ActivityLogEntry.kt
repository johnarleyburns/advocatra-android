// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import kotlinx.serialization.Serializable

/** Mirrors `packages/case/src/activity-log.ts`. Append-only audit trail. */
@Serializable
data class ActivityLogEntry(
    val id: String,
    val matterId: String,
    val timestamp: String,
    val actor: String,
    val type: String,
    val description: String,
)
