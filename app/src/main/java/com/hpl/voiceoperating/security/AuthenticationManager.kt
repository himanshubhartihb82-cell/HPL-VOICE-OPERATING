package com.hpl.voiceoperating.security

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/** Fingerprint / face / PIN check using the system dialog. */
class AuthenticationManager(private val context: Context) {
    fun available(): Boolean =
        BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

    suspend fun authenticate(title: String): Boolean {
        if (!available()) return false
        val result = CompletableDeferred<Boolean>()
        pending = result
        context.startActivity(
            Intent(context, AuthActivity::class.java)
                .putExtra("title", title)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return withTimeoutOrNull(60_000) { result.await() } ?: false
    }

    companion object {
        const val AUTHENTICATORS =
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        var pending: CompletableDeferred<Boolean>? = null
    }
}

class AuthActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = done(true)
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = done(false)
            })
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(intent.getStringExtra("title") ?: "HPL Verification")
                .setAllowedAuthenticators(AuthenticationManager.AUTHENTICATORS)
                .build()
        )
    }

    private fun done(ok: Boolean) {
        AuthenticationManager.pending?.complete(ok)
        finish()
    }

    override fun onDestroy() {
        if (isFinishing) AuthenticationManager.pending?.complete(false)
        super.onDestroy()
    }
}
