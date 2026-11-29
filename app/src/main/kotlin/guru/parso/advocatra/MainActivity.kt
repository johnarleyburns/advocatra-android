// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import guru.parso.advocatra.vault.storage.LocalVaultStore
import guru.parso.advocatra.vaultflow.BiometricAuthenticator
import guru.parso.advocatra.vaultflow.KeystoreVaultKeyStorage
import guru.parso.advocatra.vaultflow.VaultStage
import guru.parso.advocatra.vaultflow.VaultViewModel
import guru.parso.advocatra.vaultflow.ui.ConnectedScreen
import guru.parso.advocatra.vaultflow.ui.CreateVaultScreen
import guru.parso.advocatra.vaultflow.ui.LoadingScreen
import guru.parso.advocatra.vaultflow.ui.RecoveryCodeScreen
import guru.parso.advocatra.vaultflow.ui.UnlockVaultScreen
import kotlinx.coroutines.launch

/**
 * FragmentActivity, not plain ComponentActivity, because
 * BiometricPrompt needs a FragmentManager to host its dialog.
 */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel =
                remember {
                    VaultViewModel(
                        localStore = LocalVaultStore(filesDir),
                        keyStorage = KeystoreVaultKeyStorage(applicationContext),
                    )
                }
            AdvocatraApp(viewModel = viewModel, activity = this)
        }
    }
}

@Composable
fun AdvocatraApp(viewModel: VaultViewModel, activity: FragmentActivity) {
    val stage by viewModel.stage.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) { viewModel.bootstrap() }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            when (val currentStage = stage) {
                VaultStage.Bootstrapping -> LoadingScreen()

                VaultStage.CreateVault ->
                    CreateVaultScreen(
                        errorMessage = errorMessage,
                        onCreate = viewModel::createVault,
                    )

                is VaultStage.Locked ->
                    UnlockVaultScreen(
                        errorMessage = errorMessage,
                        showBiometricOption =
                            currentStage.hasStoredKey && BiometricAuthenticator.isAvailable(activity),
                        onUnlockWithPassphrase = viewModel::unlockWithPassphrase,
                        onUnlockWithRecoveryCode = viewModel::unlockWithRecoveryCode,
                        onRequestBiometricUnlock = {
                            coroutineScope.launch {
                                if (BiometricAuthenticator.authenticate(activity)) {
                                    viewModel.unlockWithStoredKey()
                                }
                            }
                        },
                    )

                is VaultStage.ShowRecoveryCode ->
                    RecoveryCodeScreen(
                        recoveryCode = currentStage.recoveryCode,
                        onAcknowledge = viewModel::acknowledgeRecoveryCode,
                    )

                is VaultStage.Connected -> ConnectedScreen(records = currentStage.records)
            }
        }
    }
}
