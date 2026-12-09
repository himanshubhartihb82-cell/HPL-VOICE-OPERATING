package com.hpl.voiceoperating.voice

import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** On-device translation (ML Kit) so that other languages reach the English command rules. */
class SpeechTranslator {
    private val clients = HashMap<String, Translator>()

    /** Hindi and English are understood directly. */
    fun needed(speechTag: String): Boolean = speechTag.substringBefore('-') !in listOf("hi", "en")

    private fun client(speechTag: String): Translator? {
        val source = TranslateLanguage.fromLanguageTag(speechTag.substringBefore('-')) ?: return null
        return clients.getOrPut(source) {
            Translation.getClient(
                TranslatorOptions.Builder()
                    .setSourceLanguage(source)
                    .setTargetLanguage(TranslateLanguage.ENGLISH)
                    .build()
            )
        }
    }

    /** Downloads the language pack once. */
    suspend fun prepare(speechTag: String): Boolean {
        if (!needed(speechTag)) return true
        val translator = client(speechTag) ?: return false
        return withTimeoutOrNull(90_000) {
            suspendCancellableCoroutine<Boolean> { cont ->
                translator.downloadModelIfNeeded()
                    .addOnSuccessListener { if (cont.isActive) cont.resume(true) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(false) }
            }
        } ?: false
    }

    suspend fun toEnglish(text: String, speechTag: String): String? {
        if (!prepare(speechTag)) return null
        val translator = client(speechTag) ?: return null
        return suspendCancellableCoroutine<String?> { cont ->
            translator.translate(text)
                .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }
    }
}
