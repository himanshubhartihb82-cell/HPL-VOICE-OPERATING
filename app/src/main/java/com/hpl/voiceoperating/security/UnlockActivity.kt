package com.hpl.voiceoperating.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Asks Android to remove the lock screen. A swipe lock opens at once; with a PIN, pattern or
 * fingerprint Android shows its own prompt and the owner completes it.
 */
class UnlockActivity : Activity() {
    private var requested = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
    }

    override fun onResume() {
        super.onResume()
        if (requested) return
        requested = true
        val keyguard = getSystemService(KeyguardManager::class.java)
        keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() = done(true)
            override fun onDismissCancelled() = done(false)
            override fun onDismissError() = done(!keyguard.isKeyguardLocked)
        })
    }

    private fun done(ok: Boolean) {
        pending?.complete(ok)
        finish()
    }

    override fun onDestroy() {
        if (isFinishing) pending?.complete(false)
        super.onDestroy()
    }

    companion object {
        private var pending: CompletableDeferred<Boolean>? = null

        suspend fun unlock(context: Context): Boolean {
            val keyguard = context.getSystemService(KeyguardManager::class.java)
            if (!keyguard.isKeyguardLocked) return true
            val result = CompletableDeferred<Boolean>()
            pending = result
            context.startActivity(Intent(context, UnlockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return withTimeoutOrNull(30_000) { result.await() } ?: false
        }
    }
}
