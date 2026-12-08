package com.hpl.voiceoperating.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class TextToSpeechManager(context: Context) {
    private val ready = CompletableDeferred<Boolean>()
    private val waiting = ConcurrentHashMap<String, CompletableDeferred<Unit>>()
    private val tts = TextToSpeech(context.applicationContext) { status ->
        ready.complete(status == TextToSpeech.SUCCESS)
    }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) = finish(utteranceId)

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) = finish(utteranceId)
            override fun onStop(utteranceId: String?, interrupted: Boolean) = finish(utteranceId)
        })
    }

    private fun finish(id: String?) {
        if (id != null) waiting.remove(id)?.complete(Unit)
    }

    /** Suspends until the sentence has been spoken, so the mic does not hear it. */
    suspend fun speak(text: String, language: String) {
        if (withTimeoutOrNull(4_000) { ready.await() } != true) return
        tts.language = if (language == "en") Locale("en", "IN") else Locale("hi", "IN")
        val id = UUID.randomUUID().toString()
        val done = CompletableDeferred<Unit>()
        waiting[id] = done
        if (tts.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) {
            waiting.remove(id)
            return
        }
        withTimeoutOrNull(5_000 + text.length * 120L) { done.await() }
    }

    fun stop() {
        tts.stop()
    }
}
