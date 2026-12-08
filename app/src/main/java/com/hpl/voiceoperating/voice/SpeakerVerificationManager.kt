package com.hpl.voiceoperating.voice

import android.content.Context
import com.hpl.voiceoperating.utils.AudioUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Recognizer

/**
 * Offline speaker embeddings (Vosk x-vectors). This is a convenience check, not strong
 * biometrics: recordings or imitation may fool it.
 */
class SpeakerVerificationManager(private val context: Context) {
    fun available() = VoskModels.hasSpeech(context) && VoskModels.hasSpeaker(context)

    /** Records for [seconds] and returns the speaker vector, or null if too little speech was heard. */
    suspend fun capture(seconds: Int = 5): FloatArray? = withContext(Dispatchers.IO) {
        val model = VoskModels.speech(context) ?: return@withContext null
        val speaker = VoskModels.speaker(context) ?: return@withContext null
        val recognizer = Recognizer(model, AudioUtils.SAMPLE_RATE.toFloat(), speaker)
        val record = AudioUtils.createRecorder()
        if (record == null) {
            recognizer.close()
            return@withContext null
        }
        var sum: FloatArray? = null
        var frames = 0

        fun collect(json: String) {
            val obj = JSONObject(json)
            val spk = obj.optJSONArray("spk") ?: return
            val weight = obj.optInt("spk_frames", 1)
            val total = sum ?: FloatArray(spk.length()).also { sum = it }
            for (i in total.indices) total[i] += spk.getDouble(i).toFloat() * weight
            frames += weight
        }

        try {
            record.startRecording()
            val buffer = ShortArray(AudioUtils.SAMPLE_RATE / 5)
            var left = AudioUtils.SAMPLE_RATE * seconds
            while (left > 0 && isActive) {
                val n = record.read(buffer, 0, buffer.size)
                if (n <= 0) break
                left -= n
                if (recognizer.acceptWaveForm(buffer, n)) collect(recognizer.result)
            }
            collect(recognizer.finalResult)
        } finally {
            record.release()
            recognizer.close()
        }
        val total = sum
        if (total == null || frames < 50) null else FloatArray(total.size) { total[it] / frames }
    }
}
