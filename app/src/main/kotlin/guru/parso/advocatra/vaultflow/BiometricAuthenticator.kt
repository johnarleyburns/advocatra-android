// SPDX-License-Identifier: AGPL-3.0-only
package guru.parso.advocatra.vaultflow

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Thin coroutine wrapper around androidx.biometric's callback-based
 * BiometricPrompt. Deliberately kept out of VaultViewModel (which has no
 * android.* import and is unit-tested without Robolectric) -- this is
 * UI-layer, device-dependent code with no local or CI verification
 * available (no emulator in this sandbox or in CI), same disclosed
 * limitation as the rest of the Compose UI here.
 */
object BiometricAuthenticator {
    fun isAvailable(activity: FragmentActivity): Boolean =
        BiometricManager.from(activity).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS

    /** Returns true only on a successful authentication; false on any error, cancel, or unavailability. */
    suspend fun authenticate(activity: FragmentActivity): Boolean =
        suspendCancellableCoroutine { continuation ->
            val prompt =
                BiometricPrompt(
                    activity,
                    ContextCompat.getMainExecutor(activity),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            if (continuation.isActive) continuation.resume(true)
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            if (continuation.isActive) continuation.resume(false)
                        }

                        // A single failed read (e.g. an unrecognized fingerprint) -- let the
                        // prompt keep showing so the user can retry; don't resume yet.
                        override fun onAuthenticationFailed() = Unit
                    },
                )
            val promptInfo =
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Unlock Advocatra")
                    .setSubtitle("Use your fingerprint or face to unlock your vault")
                    .setNegativeButtonText("Use passphrase instead")
                    .build()
            continuation.invokeOnCancellation { prompt.cancelAuthentication() }
            prompt.authenticate(promptInfo)
        }
}
