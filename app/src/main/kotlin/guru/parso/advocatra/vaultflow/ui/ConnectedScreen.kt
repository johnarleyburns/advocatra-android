// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vaultflow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import guru.parso.advocatra.vault.VaultRecords

/**
 * Plain summary rows for now, no navigation -- real per-object-type
 * List/Detail/Form screens (taxpayers, matters, tasks, correspondence,
 * documents, activity) are later PRs, same as iOS's equivalent PR.
 */
@Composable
fun ConnectedScreen(records: VaultRecords) {
    Scaffold(topBar = { TopAppBar(title = { Text("Vault Connected") }) }) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            SummaryRow("Taxpayers", records.taxpayers.size)
            HorizontalDivider()
            SummaryRow("Matters", records.matters.size)
            HorizontalDivider()
            SummaryRow("Documents", records.documents.size)
            HorizontalDivider()
            SummaryRow("Correspondence", records.correspondence.size)
            HorizontalDivider()
            SummaryRow("Tasks", records.tasks.size)
            HorizontalDivider()
            SummaryRow("Activity", records.activity.size)
        }
    }
}

@Composable
private fun SummaryRow(label: String, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label)
        Text(count.toString())
    }
}
