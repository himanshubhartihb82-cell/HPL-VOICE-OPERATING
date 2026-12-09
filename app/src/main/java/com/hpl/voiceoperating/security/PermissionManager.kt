package com.hpl.voiceoperating.security

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.hpl.voiceoperating.services.AccessibilityController

class PermissionManager(private val context: Context) {
    fun has(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun mic() = has(Manifest.permission.RECORD_AUDIO)
    fun writeSettings() = Settings.System.canWrite(context)
    fun overlay() = Settings.canDrawOverlays(context)
    fun dnd() = context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
    fun battery() = context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    fun accessibility(): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val me = ComponentName(context, AccessibilityController::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    private fun packageUri() = Uri.parse("package:${context.packageName}")
    fun writeSettingsIntent() = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, packageUri())
    fun overlayIntent() = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri())
    fun dndIntent() = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
    fun accessibilityIntent() = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    fun appDetailsIntent() = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri())

    @SuppressLint("BatteryLife")
    fun batteryIntent() = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri())
}
