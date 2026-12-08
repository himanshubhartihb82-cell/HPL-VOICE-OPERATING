package com.hpl.voiceoperating.voice

import android.content.Context
import com.hpl.voiceoperating.utils.AudioUtils
import com.hpl.voiceoperating.utils.TextUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import org.vosk.Recognizer

/** On-device keyword spotting: Vosk restricted to the wake words. No audio leaves the phone. */
class WakeWordEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    suspend fun start(words: List<String>, onDetected: () -> Unit, onError: (String) -> Unit) {
        stop()
        job = scope.launch {
            var detected = false
            try {
                val model = VoskModels.speech(context)
                if (model == null) {
                    onError("Wake word model इस APK में नहीं है। Model के साथ दोबारा build करें।")
                    return@launch
                }
                val grammar = JSONArray(words + "[unk]").toString()
                val targets = words.map { TextUtils.unify(it) }
                val recognizer = Recognizer(model, AudioUtils.SAMPLE_RATE.toFloat(), grammar)
                val record = AudioUtils.createRecorder()
                if (record == null) {
                    recognizer.close()
                    onError("Microphone उपलब्ध नहीं है।")
                    return@launch
                }
                try {
                    record.startRecording()
                    val buffer = ShortArray(AudioUtils.SAMPLE_RATE / 5)
                    while (isActive && !detected) {
                        val n = record.read(buffer, 0, buffer.size)
                        if (n < 0) {
                            onError("Microphone से आवाज़ नहीं मिल रही।")
                            break
                        }
                        if (n == 0) continue
                        val json = if (recognizer.acceptWaveForm(buffer, n)) recognizer.result else recognizer.partialResult
                        val obj = JSONObject(json)
                        val heard = TextUtils.unify(obj.optString("text") + " " + obj.optString("partial"))
                        detected = targets.any { " $heard ".contains(" $it ") }
                    }
                } finally {
                    record.release()
                    recognizer.close()
                }
            } catch (e: Exception) {
                onError("Wake word शुरू नहीं हो पाया: ${e.message}")
            }
            if (detected && isActive) onDetected()
        }
    }

    suspend fun stop() {
        job?.cancelAndJoin()
        job = null
    }
}
