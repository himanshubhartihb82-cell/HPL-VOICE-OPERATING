package com.hpl.voiceoperating.database

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf

data class WakeWord(val text: String, val enabled: Boolean)

/** Settings backed by SharedPreferences. Reading one inside Compose subscribes to changes. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val revision = mutableIntStateOf(0)

    /** Every read touches [revision] so that screens redraw after a change. */
    private fun read() = prefs.also { revision.intValue }

    private fun bool(key: String, def: Boolean) = read().getBoolean(key, def)
    private fun put(key: String, value: Any) {
        val e = prefs.edit()
        when (value) {
            is Boolean -> e.putBoolean(key, value)
            is Int -> e.putInt(key, value)
            is Float -> e.putFloat(key, value)
            else -> e.putString(key, value.toString())
        }
        e.apply()
        revision.intValue++
    }

    var onboarded: Boolean get() = bool("onboarded", false); set(v) = put("onboarded", v)
    var assistantEnabled: Boolean get() = bool("assistant", true); set(v) = put("assistant", v)
    var wakeEnabled: Boolean get() = bool("wake", true); set(v) = put("wake", v)
    var continuous: Boolean get() = bool("continuous", true); set(v) = put("continuous", v)
    var voiceResponse: Boolean get() = bool("voice", true); set(v) = put("voice", v)
    var preferOffline: Boolean get() = bool("offline", false); set(v) = put("offline", v)
    var privateCommands: Boolean get() = bool("private", true); set(v) = put("private", v)
    var deviceAuthFallback: Boolean get() = bool("fallback", true); set(v) = put("fallback", v)
    var aiEnabled: Boolean get() = bool("ai", false); set(v) = put("ai", v)
    var aiConsent: Boolean get() = bool("aiConsent", false); set(v) = put("aiConsent", v)

    /** "hi" or "en". */
    var language: String get() = read().getString("lang", "hi") ?: "hi"; set(v) = put("lang", v)
    var timeoutSeconds: Int get() = read().getInt("timeout", 20); set(v) = put("timeout", v)
    var voiceThreshold: Float get() = read().getFloat("threshold", 0.5f); set(v) = put("threshold", v)
    var aiUrl: String
        get() = read().getString("aiUrl", null)
            ?: "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
        set(v) = put("aiUrl", v)
    var aiModel: String get() = read().getString("aiModel", null) ?: "gemini-3.8-flash"; set(v) = put("aiModel", v)

    var customWakeWords: List<WakeWord>
        get() = (read().getString("wakeWords", "") ?: "").split("\n").filter { it.isNotBlank() }
            .map { WakeWord(it.substringBeforeLast("|"), it.substringAfterLast("|") == "1") }
        set(v) = put("wakeWords", v.joinToString("\n") { "${it.text}|${if (it.enabled) 1 else 0}" })

    /** HIMANSHU is always part of the list; custom words are added to it. */
    fun activeWakeWords(): List<String> =
        listOf("हिमांशु", "हिमांशू", "हिम अंशु") +
            customWakeWords.filter { it.enabled }.map { it.text.lowercase().trim() }
}
