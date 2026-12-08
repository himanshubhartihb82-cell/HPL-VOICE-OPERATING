package com.hpl.voiceoperating.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

sealed class SpeechResult {
    data class Text(val text: String) : SpeechResult()
    object Silence : SpeechResult()
    data class Error(val message: String, val fatal: Boolean) : SpeechResult()
}

/** One-shot wrapper around Android SpeechRecognizer (must run on the main thread). */
class SpeechRecognitionManager(private val context: Context) {

    suspend fun listen(language: String, preferOffline: Boolean): SpeechResult = withContext(Dispatchers.Main) {
        val onDevice = preferOffline && Build.VERSION.SDK_INT >= 31 &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        if (!onDevice && !SpeechRecognizer.isRecognitionAvailable(context)) {
            return@withContext SpeechResult.Error("इस फोन में Speech Recognition उपलब्ध नहीं है। Google app install या enable करें।", true)
        }
        val recognizer = if (onDevice && Build.VERSION.SDK_INT >= 31) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        } else {
            SpeechRecognizer.createSpeechRecognizer(context)
        }
        try {
            withTimeoutOrNull(20_000) { await(recognizer, language, preferOffline) } ?: SpeechResult.Silence
        } finally {
            recognizer.destroy()
        }
    }

    private suspend fun await(recognizer: SpeechRecognizer, language: String, offline: Boolean): SpeechResult =
        suspendCancellableCoroutine { cont ->
            fun finish(r: SpeechResult) {
                if (cont.isActive) cont.resume(r)
            }
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    finish(if (text.isNullOrBlank()) SpeechResult.Silence else SpeechResult.Text(text))
                }

                override fun onError(error: Int) {
                    finish(
                        when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechResult.Silence
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                SpeechResult.Error("Microphone permission उपलब्ध नहीं है।", true)
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                SpeechResult.Error("Internet की समस्या है।", false)
                            12, 13 -> SpeechResult.Error("चुनी हुई भाषा इस फोन पर उपलब्ध नहीं है।", true)
                            else -> SpeechResult.Error("Speech recognition error $error", false)
                        }
                    )
                }

                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val tag = if (language == "en") "en-IN" else "hi-IN"
            recognizer.startListening(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, offline)
                    .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            )
        }
}
