// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vaultflow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun CreateVaultScreen(
    errorMessage: String?,
    onCreate: (passphrase: String) -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }

    Scaffold(topBar = { TopAppBar(title = { Text("Create Your Vault") }) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Choose a passphrase. You'll also get a one-time recovery code -- losing both makes your vault permanently unrecoverable.")
            OutlinedTextField(
                value = passphrase,
                onValueChange = { passphrase = it },
                label = { Text("Passphrase") },
                modifier = Modifier.fillMaxWidth(),
            )
            errorMessage?.let { Text(it) }
            Button(
                onClick = { onCreate(passphrase) },
                enabled = passphrase.isNotBlank(),
            ) {
                Text("Create Vault")
            }
        }
    }
}
