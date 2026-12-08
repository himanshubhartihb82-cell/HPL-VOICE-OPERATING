package com.hpl.voiceoperating.voice

import android.content.Context
import com.hpl.voiceoperating.BuildConfig
import org.vosk.Model
import org.vosk.SpeakerModel
import java.io.File

/**
 * Offline models bundled in assets (downloaded by scripts/download_models.sh at build time).
 * Calls are blocking: use from a background thread.
 */
object VoskModels {
    private var speech: Model? = null
    private var speaker: SpeakerModel? = null

    fun hasSpeech(context: Context) = !context.assets.list("model-wake").isNullOrEmpty()
    fun hasSpeaker(context: Context) = !context.assets.list("model-spk").isNullOrEmpty()

    @Synchronized
    fun speech(context: Context): Model? {
        if (speech == null && hasSpeech(context)) speech = Model(unpack(context, "model-wake").absolutePath)
        return speech
    }

    @Synchronized
    fun speaker(context: Context): SpeakerModel? {
        if (speaker == null && hasSpeaker(context)) speaker = SpeakerModel(unpack(context, "model-spk").absolutePath)
        return speaker
    }

    private fun unpack(context: Context, name: String): File {
        val target = File(context.filesDir, name)
        val marker = File(target, ".complete")
        val version = BuildConfig.VERSION_CODE.toString()
        if (marker.exists() && marker.readText() == version) return target
        target.deleteRecursively()
        copy(context, name, target)
        marker.writeText(version)
        return target
    }

    private fun copy(context: Context, path: String, target: File) {
        val children = context.assets.list(path).orEmpty()
        if (children.isEmpty()) {
            context.assets.open(path).use { input -> target.outputStream().use { input.copyTo(it) } }
        } else {
            target.mkdirs()
            children.forEach { copy(context, "$path/$it", File(target, it)) }
        }
    }
}
