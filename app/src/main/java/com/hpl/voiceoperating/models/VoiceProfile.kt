package com.hpl.voiceoperating.models

/** Averaged speaker embedding of the phone owner. */
class VoiceProfile(val vector: FloatArray) {
    fun serialize(): String = vector.joinToString(",")

    companion object {
        fun parse(s: String): VoiceProfile? {
            val v = s.split(",").mapNotNull { it.toFloatOrNull() }
            return if (v.isEmpty()) null else VoiceProfile(v.toFloatArray())
        }
    }
}
