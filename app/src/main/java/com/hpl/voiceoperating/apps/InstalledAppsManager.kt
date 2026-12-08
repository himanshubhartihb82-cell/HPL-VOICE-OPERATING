package com.hpl.voiceoperating.apps

import android.content.Context
import android.content.Intent

data class AppInfo(val label: String, val packageName: String)

/** Lists launchable apps. The <queries> entry in the manifest makes them visible. */
class InstalledAppsManager(private val context: Context) {
    fun list(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}
