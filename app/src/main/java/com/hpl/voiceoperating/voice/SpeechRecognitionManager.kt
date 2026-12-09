package com.hpl.voiceoperating.voice

import android.content.Context
import android.content.Intent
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
    /** Best guess first. */
    data class Text(val alternatives: List<String>) : SpeechResult()
    object Silence : SpeechResult()
    data class Error(val key: String, val fatal: Boolean) : SpeechResult()
}

/** One-shot wrapper around Android SpeechRecognizer (must run on the main thread). */
class SpeechRecognitionManager(private val context: Context) {

    suspend fun listen(languageTag: String): SpeechResult = withContext(Dispatchers.Main) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            return@withContext SpeechResult.Error("no_speech", true)
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        try {
            withTimeoutOrNull(20_000) { await(recognizer, languageTag) } ?: SpeechResult.Silence
        } finally {
            recognizer.destroy()
        }
    }

    private suspend fun await(recognizer: SpeechRecognizer, languageTag: String): SpeechResult =
        suspendCancellableCoroutine { cont ->
            fun finish(r: SpeechResult) {
                if (cont.isActive) cont.resume(r)
            }
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    val texts = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.filter { it.isNotBlank() }.orEmpty()
                    finish(if (texts.isEmpty()) SpeechResult.Silence else SpeechResult.Text(texts))
                }

                override fun onError(error: Int) {
                    finish(
                        when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechResult.Silence
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS, 12, 13 -> SpeechResult.Error("speech_error", true)
                            else -> SpeechResult.Error("speech_error", false)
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
            recognizer.startListening(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                    .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                    .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            )
        }
}
