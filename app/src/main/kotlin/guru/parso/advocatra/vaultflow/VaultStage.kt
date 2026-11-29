// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vaultflow

import guru.parso.advocatra.vault.VaultRecords

/** Mirrors iOS's VaultFlowViewModel.Stage -- same shape, independently implemented. */
sealed interface VaultStage {
    data object Bootstrapping : VaultStage

    data object CreateVault : VaultStage

    /** [hasStoredKey] tells the UI whether to offer a biometric-unlock button at all. */
    data class Locked(val hasStoredKey: Boolean) : VaultStage

    data class ShowRecoveryCode(val recoveryCode: String) : VaultStage

    data class Connected(val records: VaultRecords) : VaultStage
}
