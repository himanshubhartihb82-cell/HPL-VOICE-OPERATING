package com.hpl.voiceoperating.apps

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import com.hpl.voiceoperating.utils.AppUtils
import com.hpl.voiceoperating.utils.TextUtils

enum class LaunchResult { OK, NOT_INSTALLED, BLOCKED }

class AppLauncherManager(private val context: Context, private val installed: InstalledAppsManager) {

    /** Spoken Hindi names mapped to the usual English app label. */
    private val aliases = mapOf(
        "व्हाट्सएप" to "whatsapp", "व्हाट्सऐप" to "whatsapp", "वॉट्सऐप" to "whatsapp",
        "यूट्यूब" to "youtube", "इंस्टाग्राम" to "instagram", "इंस्टा" to "instagram",
        "फेसबुक" to "facebook", "क्रोम" to "chrome", "कैमरा" to "camera", "गैलरी" to "gallery",
        "कैलकुलेटर" to "calculator", "फोन" to "phone", "सेटिंग" to "settings", "सेटिंग्स" to "settings",
        "टेलीग्राम" to "telegram", "मैप" to "maps", "मैप्स" to "maps", "प्ले स्टोर" to "play store",
        "जीमेल" to "gmail", "घड़ी" to "clock", "कैलेंडर" to "calendar", "फाइल" to "files",
        "फाइल्स" to "files", "ब्राउजर" to "browser", "मैसेज" to "messages", "संगीत" to "music"
    ).mapKeys { TextUtils.unify(it.key) }

    fun find(spoken: String): AppInfo? {
        val name = aliases[TextUtils.normalize(spoken)] ?: spoken
        return TextUtils.best(name, installed.list()) { it.label }
    }

    fun open(spoken: String): Pair<LaunchResult, String> {
        val name = aliases[TextUtils.normalize(spoken)] ?: TextUtils.normalize(spoken)
        val system: Intent? = when (name) {
            "settings", "setting" -> Intent(Settings.ACTION_SETTINGS)
            "camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            "phone", "dialer" -> Intent(Intent.ACTION_DIAL)
            "gallery" -> category(Intent.CATEGORY_APP_GALLERY)
            "calculator" -> category(Intent.CATEGORY_APP_CALCULATOR)
            "calendar" -> category(Intent.CATEGORY_APP_CALENDAR)
            "messages" -> category(Intent.CATEGORY_APP_MESSAGING)
            "browser" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
            else -> null
        }
        if (system != null && AppUtils.start(context, system)) return LaunchResult.OK to name
        val app = find(name) ?: return (if (system != null) LaunchResult.BLOCKED else LaunchResult.NOT_INSTALLED) to name
        return openPackage(app.packageName) to app.label
    }

    fun openPackage(packageName: String): LaunchResult {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return LaunchResult.NOT_INSTALLED
        return if (AppUtils.start(context, intent)) LaunchResult.OK else LaunchResult.BLOCKED
    }

    private fun category(category: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)
}
