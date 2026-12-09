package com.hpl.voiceoperating.utils

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.Settings
import android.view.KeyEvent
import com.hpl.voiceoperating.models.LevelKind
import com.hpl.voiceoperating.models.MediaKind
import kotlin.math.roundToInt

object DeviceUtils {
    fun isLocked(context: Context) = context.getSystemService(KeyguardManager::class.java).isKeyguardLocked

    /** Turns the screen on when the wake word is heard. */
    @Suppress("DEPRECATION")
    fun wakeScreen(context: Context) {
        context.getSystemService(PowerManager::class.java).newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP, "hpl:screen"
        ).acquire(8_000)
    }

    fun media(context: Context, kind: MediaKind) {
        val code = when (kind) {
            MediaKind.PLAY -> KeyEvent.KEYCODE_MEDIA_PLAY
            MediaKind.PAUSE -> KeyEvent.KEYCODE_MEDIA_PAUSE
            MediaKind.NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
            MediaKind.PREVIOUS -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
        }
        val audio = context.getSystemService(AudioManager::class.java)
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    /** Changes media volume and returns the new level in percent. */
    fun volume(context: Context, kind: LevelKind, percent: Int): Int {
        val audio = context.getSystemService(AudioManager::class.java)
        val stream = AudioManager.STREAM_MUSIC
        val max = audio.getStreamMaxVolume(stream)
        val now = audio.getStreamVolume(stream)
        val step = maxOf(1, max / 5)
        val target = when (kind) {
            LevelKind.UP -> now + step
            LevelKind.DOWN -> now - step
            LevelKind.MAX -> max
            LevelKind.MIN -> 1
            LevelKind.MUTE -> 0
            LevelKind.SET -> (max * percent / 100f).roundToInt()
        }.coerceIn(0, max)
        audio.setStreamVolume(stream, target, AudioManager.FLAG_SHOW_UI)
        return (target * 100f / max).roundToInt()
    }

    /** Requires "Modify system settings". Returns the new brightness in percent. */
    fun brightness(context: Context, kind: LevelKind, percent: Int): Int {
        val resolver = context.contentResolver
        val now = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 128) * 100 / 255
        val target = when (kind) {
            LevelKind.UP -> now + 25
            LevelKind.DOWN -> now - 25
            LevelKind.MAX -> 100
            LevelKind.MIN, LevelKind.MUTE -> 2
            LevelKind.SET -> percent
        }.coerceIn(2, 100)
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, (target * 255 / 100).coerceIn(1, 255))
        return target
    }

    fun torch(context: Context, on: Boolean): Boolean = try {
        val manager = context.getSystemService(CameraManager::class.java)
        val id = manager.cameraIdList.firstOrNull {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        if (id != null) manager.setTorchMode(id, on)
        id != null
    } catch (e: Exception) {
        false
    }

    /** Requires Do Not Disturb access. */
    fun dnd(context: Context, on: Boolean) {
        context.getSystemService(NotificationManager::class.java).setInterruptionFilter(
            if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL
        )
    }

    /** Percentage to charging state. */
    fun battery(context: Context): Pair<Int, Boolean> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        return (level * 100 / maxOf(1, scale)) to charging
    }
}
