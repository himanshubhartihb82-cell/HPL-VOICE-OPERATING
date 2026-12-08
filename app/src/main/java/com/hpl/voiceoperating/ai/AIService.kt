package com.hpl.voiceoperating.ai

import com.hpl.voiceoperating.database.SettingsStore
import com.hpl.voiceoperating.security.SecureStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Talks to any OpenAI-compatible chat endpoint (Gemini by default).
 * The key is typed in by the user and kept encrypted; nothing is hard-coded in the APK.
 */
class AIService(private val settings: SettingsStore, private val storage: SecureStorage) {
    var apiKey: String
        get() = storage.get("ai_key") ?: ""
        set(v) = if (v.isBlank()) storage.remove("ai_key") else storage.put("ai_key", v.trim())

    fun usable() = settings.aiEnabled && settings.aiConsent && apiKey.isNotBlank()

    /** [history] holds role ("user"/"assistant") to text. */
    suspend fun chat(history: List<Pair<String, String>>, system: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(settings.aiUrl.startsWith("https://")) { "AI URL https:// से शुरू होना चाहिए" }
            val messages = JSONArray().put(JSONObject().put("role", "system").put("content", system))
            history.forEach { messages.put(JSONObject().put("role", it.first).put("content", it.second)) }
            val body = JSONObject().put("model", settings.aiModel).put("messages", messages).toString()
            val connection = URL(settings.aiUrl).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 15_000
                connection.readTimeout = 60_000
                connection.doOutput = true
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Authorization", "Bearer $apiKey")
                connection.outputStream.use { it.write(body.toByteArray()) }
                val code = connection.responseCode
                if (code !in 200..299) {
                    val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    error("AI server error $code ${detail.take(200)}")
                }
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                JSONObject(response).getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content").trim()
            } finally {
                connection.disconnect()
            }
        }
    }

    /** Asks the model to rewrite a free-form request as commands the local parser understands. */
    suspend fun interpret(text: String): List<String> {
        val system = "You convert a Hindi/English/Hinglish request into phone commands. " +
            "Reply with ONLY a JSON array of strings, each one of: 'open APPNAME', 'search QUERY on youtube', " +
            "'search QUERY', 'volume up', 'volume down', 'brightness up', 'brightness down', 'torch on', " +
            "'torch off', 'what time is it', 'battery percentage batao', 'open gallery'. " +
            "If it is a question or cannot be done with these, reply []."
        val reply = chat(listOf("user" to text), system).getOrNull() ?: return emptyList()
        return runCatching {
            val array = JSONArray(reply.substring(reply.indexOf('['), reply.lastIndexOf(']') + 1))
            List(array.length()) { array.getString(it) }.take(5)
        }.getOrDefault(emptyList())
    }
}
