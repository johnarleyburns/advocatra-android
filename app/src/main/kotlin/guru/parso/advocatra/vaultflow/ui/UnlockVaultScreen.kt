// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vaultflow.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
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
fun UnlockVaultScreen(
    errorMessage: String?,
    showBiometricOption: Boolean,
    onUnlockWithPassphrase: (passphrase: String) -> Unit,
    onUnlockWithRecoveryCode: (recoveryCode: String) -> Unit,
    onRequestBiometricUnlock: () -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }
    var recoveryCode by remember { mutableStateOf("") }
    var usingRecoveryCode by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text("Unlock Your Vault") }) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showBiometricOption) {
                Button(onClick = onRequestBiometricUnlock, modifier = Modifier.fillMaxWidth()) {
                    Text("Unlock with biometrics")
                }
                Text("or")
            }

            if (usingRecoveryCode) {
                OutlinedTextField(
                    value = recoveryCode,
                    onValueChange = { recoveryCode = it },
                    label = { Text("Recovery code") },
                    modifier = Modifier.fillMaxWidth(),
                )
                errorMessage?.let { Text(it) }
                Button(
                    onClick = { onUnlockWithRecoveryCode(recoveryCode) },
                    enabled = recoveryCode.isNotBlank(),
                ) {
                    Text("Unlock")
                }
            } else {
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Passphrase") },
                    modifier = Modifier.fillMaxWidth(),
                )
                errorMessage?.let { Text(it) }
                Button(
                    onClick = { onUnlockWithPassphrase(passphrase) },
                    enabled = passphrase.isNotBlank(),
                ) {
                    Text("Unlock")
                }
            }

            OutlinedButton(onClick = { usingRecoveryCode = !usingRecoveryCode }) {
                Text(if (usingRecoveryCode) "Use passphrase instead" else "Use recovery code instead")
            }
        }
    }
}
