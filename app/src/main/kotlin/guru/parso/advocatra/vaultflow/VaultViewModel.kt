// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vaultflow

import guru.parso.advocatra.vault.VaultAccess
import guru.parso.advocatra.vault.VaultRecords
import guru.parso.advocatra.vault.VaultSnapshot
import guru.parso.advocatra.vault.VaultUnlockException
import guru.parso.advocatra.vault.storage.LocalVaultStore
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val APP_VERSION = "0.1.0"

/**
 * Mirrors iOS's VaultFlowViewModel: same stage machine
 * (bootstrapping/createVault/locked/showRecoveryCode/connected),
 * independently implemented. Deliberately has no android.* import at
 * all -- [localStore] is already plain-JVM (LocalVaultStore takes an
 * injected File), and [keyStorage] is an interface, so this whole class
 * is unit-testable in a plain JVM test against a fake, the same
 * discipline as the rest of this project. Real per-object-type
 * navigation/CRUD (taxpayers, matters, ...) is later PRs -- this stage
 * machine only gets the app to a real "connected" screen.
 */
class VaultViewModel(
    private val localStore: LocalVaultStore,
    private val keyStorage: VaultKeyStorage,
    private val now: () -> String = { Instant.now().toString() },
) {
    private val _stage = MutableStateFlow<VaultStage>(VaultStage.Bootstrapping)
    val stage: StateFlow<VaultStage> = _stage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var masterKeyMaterial: ByteArray? = null

    /** Decides the starting stage: no manifest yet -> create; manifest exists -> locked (never auto-unlocks). */
    fun bootstrap() {
        val manifest = localStore.loadManifest()
        _stage.value =
            if (manifest == null) {
                VaultStage.CreateVault
            } else {
                VaultStage.Locked(hasStoredKey = keyStorage.load() != null)
            }
    }

    fun createVault(passphrase: String) {
        _errorMessage.value = null
        val vaultId = UUID.randomUUID().toString()
        val result = VaultAccess.createVault(vaultId, APP_VERSION, now(), passphrase)
        localStore.saveManifest(result.manifest)
        masterKeyMaterial = result.masterKeyMaterial
        keyStorage.save(result.masterKeyMaterial)
        _stage.value = VaultStage.ShowRecoveryCode(result.recoveryCode)
    }

    /** Called once the recovery code has been shown and acknowledged by the user. */
    fun acknowledgeRecoveryCode() {
        val manifest = localStore.loadManifest() ?: return
        loadConnected(manifest.vaultId)
    }

    fun unlockWithPassphrase(passphrase: String) {
        val manifest = localStore.loadManifest() ?: return
        _errorMessage.value = null
        try {
            val key = VaultAccess.unlockWithPassphrase(manifest, passphrase)
            masterKeyMaterial = key
            keyStorage.save(key)
            loadConnected(manifest.vaultId)
        } catch (e: VaultUnlockException) {
            _errorMessage.value = "Incorrect passphrase."
        }
    }

    fun unlockWithRecoveryCode(recoveryCode: String) {
        val manifest = localStore.loadManifest() ?: return
        _errorMessage.value = null
        try {
            val key = VaultAccess.unlockWithRecoveryCode(manifest, recoveryCode)
            masterKeyMaterial = key
            keyStorage.save(key)
            loadConnected(manifest.vaultId)
        } catch (e: VaultUnlockException) {
            _errorMessage.value = "Incorrect recovery code."
        }
    }

    /**
     * Called by the UI after it has already run a successful
     * BiometricPrompt authentication -- this function itself does no
     * biometric work, it only reads the key the prompt gated access to.
     * Returns false if there was nothing stored to unlock with (the UI
     * shouldn't have offered this path in that case).
     */
    fun unlockWithStoredKey(): Boolean {
        val manifest = localStore.loadManifest() ?: return false
        val key = keyStorage.load() ?: return false
        masterKeyMaterial = key
        loadConnected(manifest.vaultId)
        return true
    }

    private fun loadConnected(vaultId: String) {
        val key = masterKeyMaterial ?: return
        val snapshot = localStore.loadSnapshot()
        val records = if (snapshot != null) VaultSnapshot.decryptRecords(snapshot, key, vaultId) else VaultRecords()
        _stage.value = VaultStage.Connected(records)
    }
}
