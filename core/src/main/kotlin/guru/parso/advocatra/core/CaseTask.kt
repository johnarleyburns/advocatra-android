// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Mirrors `packages/case/src/task.ts`. */
@Serializable
enum class CaseTaskStatus {
    @SerialName("open") OPEN,
    @SerialName("done") DONE,
}

@Serializable
data class CaseTask(
    val id: String,
    val matterId: String,
    val title: String,
    val dueDate: String? = null,
    val status: CaseTaskStatus,
    val assignedTo: String? = null,
    val reminderDate: String? = null,
) {
    init {
        if (title.isEmpty()) throw CaseValidationException("title", "must not be empty")
    }
}

/**
 * A task is overdue if it's still open and its due date has passed [now].
 * Mirrors `isTaskOverdue` in `packages/case/src/task.ts`.
 */
fun isTaskOverdue(task: CaseTask, now: Instant): Boolean {
    if (task.status != CaseTaskStatus.OPEN || task.dueDate == null) return false
    val due = LocalDate.parse(task.dueDate).atStartOfDay(ZoneOffset.UTC).toInstant()
    return due < now
}
