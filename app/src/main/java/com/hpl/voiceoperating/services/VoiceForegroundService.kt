package com.hpl.voiceoperating.services

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.hpl.voiceoperating.HplApp
import com.hpl.voiceoperating.MainActivity
import com.hpl.voiceoperating.R
import com.hpl.voiceoperating.i18n.Strings
import com.hpl.voiceoperating.models.AssistantState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** Keeps the microphone working when the app is closed or the screen is off. */
class VoiceForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var watcher: Job? = null
    private var cpuLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("WakelockTimeout")
    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Assistant", NotificationManager.IMPORTANCE_LOW)
        )
        // Without this many phones stop processing audio once the screen is off.
        cpuLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hpl:listening")
            .apply { acquire() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        val graph = (application as HplApp).graph
        try {
            val type = if (Build.VERSION.SDK_INT >= 30) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
            ServiceCompat.startForeground(this, ID, notification(graph.session.state.value), type)
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        graph.session.onServiceStarted(intent?.action == ACTION_ACTIVATE)
        if (watcher == null) {
            watcher = scope.launch {
                graph.session.state.onEach {
                    getSystemService(NotificationManager::class.java).notify(ID, notification(it))
                }.collect()
            }
        }
        return START_NOT_STICKY
    }

    private fun notification(state: AssistantState): Notification {
        val language = (application as HplApp).graph.settings.appLanguage
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(
            this, 1, Intent(this, VoiceForegroundService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_mic)
            .setContentTitle("HPL VOICE OPERATING")
            .setContentText(Strings.get(language, "st_" + state.name.lowercase(java.util.Locale.ROOT)))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .addAction(R.drawable.ic_mic, Strings.get(language, "stop"), stop)
            .build()
    }

    override fun onDestroy() {
        scope.cancel()
        cpuLock?.let { if (it.isHeld) it.release() }
        (application as HplApp).graph.session.onServiceStopped()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "assistant"
        private const val ID = 1
        private const val ACTION_STOP = "com.hpl.voiceoperating.STOP"
        private const val ACTION_ACTIVATE = "com.hpl.voiceoperating.ACTIVATE"

        /** Call only while the app is visible and the microphone is allowed (Android 14 rule). */
        fun start(context: Context, activate: Boolean) {
            val intent = Intent(context, VoiceForegroundService::class.java)
            if (activate) intent.action = ACTION_ACTIVATE
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, VoiceForegroundService::class.java))
        }
    }
}
