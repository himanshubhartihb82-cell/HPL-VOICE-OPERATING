package com.hpl.voiceoperating.voice

import com.hpl.voiceoperating.models.VoiceProfile
import com.hpl.voiceoperating.security.SecureStorage
import com.hpl.voiceoperating.utils.AudioUtils

/** Builds and stores the owner's voice profile. Only the numeric vector is saved, never audio. */
class VoiceEnrollmentManager(private val storage: SecureStorage) {
    val phrases = listOf(
        "मेरा नाम हिमांशु है और यह मेरा अपना फोन है।",
        "यह मेरी आवाज़ है, इसे ध्यान से पहचानिए।",
        "HPL Voice Operating मेरे फोन का सहायक है।",
        "मेरा फोन मेरी आवाज़ से नियंत्रित होगा।"
    )
    private val samples = mutableListOf<FloatArray>()
    val sampleCount get() = samples.size

    fun restart() = samples.clear()

    /** Returns true once the profile has been saved. */
    fun add(sample: FloatArray): Boolean {
        samples.add(sample)
        if (samples.size < phrases.size) return false
        val mean = FloatArray(sample.size) { i -> samples.map { it[i] }.average().toFloat() }
        storage.put(KEY, VoiceProfile(mean).serialize())
        samples.clear()
        return true
    }

    fun profile(): VoiceProfile? = storage.get(KEY)?.let { VoiceProfile.parse(it) }

    fun score(sample: FloatArray): Float = profile()?.let { AudioUtils.cosine(it.vector, sample) } ?: 0f

    fun reset() {
        samples.clear()
        storage.remove(KEY)
    }

    private companion object {
        const val KEY = "voice_profile"
    }
}
