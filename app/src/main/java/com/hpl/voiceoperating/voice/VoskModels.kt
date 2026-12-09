package com.hpl.voiceoperating.voice

import android.content.Context
import com.hpl.voiceoperating.BuildConfig
import org.vosk.Model
import java.io.File

/** Offline model bundled in assets (scripts/download_models.sh). Calls are blocking. */
object VoskModels {
    private var speech: Model? = null

    fun available(context: Context) = !context.assets.list("model-wake").isNullOrEmpty()

    @Synchronized
    fun speech(context: Context): Model? {
        if (speech == null && available(context)) speech = Model(unpack(context, "model-wake").absolutePath)
        return speech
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
