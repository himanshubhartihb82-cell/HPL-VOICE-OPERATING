package com.hpl.voiceoperating.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONArray
import org.json.JSONObject

/** A user-made command: say [phrase] and [command] (or the app [packageName]) runs. */
data class VoiceCommand(
    val id: Long,
    val phrase: String,
    val command: String = "",
    val packageName: String = "",
    /** What the offline recognizer heard when the user taught this phrase. */
    val heard: List<String> = emptyList()
)

/** Everything is stored on the phone. Reading a value inside Compose subscribes to changes. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("hpl", Context.MODE_PRIVATE)
    private val revision = mutableIntStateOf(0)

    private fun read() = prefs.also { revision.intValue }

    private fun put(key: String, value: Any) {
        val e = prefs.edit()
        when (value) {
            is Boolean -> e.putBoolean(key, value)
            is Int -> e.putInt(key, value)
            else -> e.putString(key, value.toString())
        }
        e.apply()
        revision.intValue++
    }

    var onboarded: Boolean get() = read().getBoolean("onboarded", false); set(v) = put("onboarded", v)
    var wakeEnabled: Boolean get() = read().getBoolean("wake", true); set(v) = put("wake", v)
    var continuous: Boolean get() = read().getBoolean("continuous", true); set(v) = put("continuous", v)
    var voiceReply: Boolean get() = read().getBoolean("reply", true); set(v) = put("reply", v)
    var lockedCalls: Boolean get() = read().getBoolean("lockedCalls", false); set(v) = put("lockedCalls", v)

    /** Language of the screens and spoken replies. */
    var appLanguage: String get() = read().getString("appLang", "hi") ?: "hi"; set(v) = put("appLang", v)

    /** Language the user speaks, as a recognizer tag such as "hi-IN". */
    var speechLanguage: String get() = read().getString("speechLang", "hi-IN") ?: "hi-IN"; set(v) = put("speechLang", v)

    /** "system", "dark" or "light". */
    var theme: String get() = read().getString("theme", "system") ?: "system"; set(v) = put("theme", v)
    var accent: Int get() = read().getInt("accent", 0); set(v) = put("accent", v)

    /** Extra wake phrases: typed or taught by voice. "हिमांशु" is always active. */
    var wakeWords: List<String>
        get() = (read().getString("wakeWords", "") ?: "").split("\n").filter { it.isNotBlank() }
        set(v) = put("wakeWords", v.distinct().joinToString("\n"))

    var commands: List<VoiceCommand>
        get() = runCatching {
            val array = JSONArray(read().getString("commands", "[]") ?: "[]")
            List(array.length()) { i ->
                val o = array.getJSONObject(i)
                val heard = o.optJSONArray("heard") ?: JSONArray()
                VoiceCommand(
                    o.getLong("id"), o.getString("phrase"), o.optString("command"), o.optString("package"),
                    List(heard.length()) { heard.getString(it) }
                )
            }
        }.getOrDefault(emptyList())
        set(v) {
            val array = JSONArray()
            v.forEach {
                array.put(
                    JSONObject().put("id", it.id).put("phrase", it.phrase).put("command", it.command)
                        .put("package", it.packageName).put("heard", JSONArray(it.heard))
                )
            }
            put("commands", array.toString())
        }
}
