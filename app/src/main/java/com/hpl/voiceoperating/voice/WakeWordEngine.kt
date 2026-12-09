package com.hpl.voiceoperating.voice

import android.content.Context
import com.hpl.voiceoperating.utils.AudioUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Recognizer

/**
 * Offline listening in standby. It transcribes freely and compares the sound of the text with
 * the trigger phrases, so any name or saved command can wake it. No audio leaves the phone.
 */
class WakeWordEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    /**
     * [phrases] are checked in order; [onDetected] receives the index of the first match.
     * [onError] receives a key of the string table.
     */
    suspend fun start(
        phrases: List<String>,
        onHeard: (String) -> Unit,
        onDetected: (Int) -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        job = scope.launch {
            var found = -1
            try {
                val model = VoskModels.speech(context)
                if (model == null) {
                    onError("no_model")
                    return@launch
                }
                val recognizer = Recognizer(model, AudioUtils.SAMPLE_RATE.toFloat())
                val record = AudioUtils.createRecorder()
                if (record == null) {
                    recognizer.close()
                    onError("mic_busy")
                    return@launch
                }
                try {
                    record.startRecording()
                    val buffer = ShortArray(AudioUtils.SAMPLE_RATE / 5)
                    while (isActive && found < 0) {
                        val n = record.read(buffer, 0, buffer.size)
                        if (n < 0) {
                            onError("mic_busy")
                            break
                        }
                        if (n == 0) continue
                        val finished = recognizer.acceptWaveForm(buffer, n)
                        val json = JSONObject(if (finished) recognizer.result else recognizer.partialResult)
                        val heard = json.optString(if (finished) "text" else "partial")
                        if (heard.isBlank()) continue
                        onHeard(heard)
                        found = phrases.indexOfFirst { WakeMatcher.matches(heard, it) }
                    }
                } finally {
                    record.release()
                    recognizer.close()
                }
            } catch (e: Exception) {
                onError("mic_busy")
            }
            if (found >= 0 && isActive) onDetected(found)
        }
    }

    suspend fun stop() {
        job?.cancelAndJoin()
        job = null
    }

    /** Used for teaching: what does the offline recognizer hear in the next few seconds? */
    suspend fun transcribe(seconds: Int = 3): String = withContext(Dispatchers.IO) {
        val model = VoskModels.speech(context) ?: return@withContext ""
        val recognizer = Recognizer(model, AudioUtils.SAMPLE_RATE.toFloat())
        val record = AudioUtils.createRecorder()
        if (record == null) {
            recognizer.close()
            return@withContext ""
        }
        val text = StringBuilder()
        try {
            record.startRecording()
            val buffer = ShortArray(AudioUtils.SAMPLE_RATE / 5)
            var left = AudioUtils.SAMPLE_RATE * seconds
            while (left > 0 && isActive) {
                val n = record.read(buffer, 0, buffer.size)
                if (n <= 0) break
                left -= n
                if (recognizer.acceptWaveForm(buffer, n)) {
                    text.append(' ').append(JSONObject(recognizer.result).optString("text"))
                }
            }
            text.append(' ').append(JSONObject(recognizer.finalResult).optString("text"))
        } finally {
            record.release()
            recognizer.close()
        }
        text.toString().replace("[unk]", "").trim().replace(Regex("\\s+"), " ")
    }
}
