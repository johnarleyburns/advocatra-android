// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vaultflow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Shown exactly once, right after vault creation. Never shown again -- the code isn't stored. */
@Composable
fun RecoveryCodeScreen(
    recoveryCode: String,
    onAcknowledge: () -> Unit,
) {
    Scaffold(topBar = { TopAppBar(title = { Text("Save Your Recovery Code") }) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Write this down and store it somewhere safe. It's the only way back into your vault if you forget your passphrase -- it will not be shown again.")
            Text(recoveryCode, style = MaterialTheme.typography.headlineSmall)
            Button(onClick = onAcknowledge) {
                Text("I've saved it")
            }
        }
    }
}
