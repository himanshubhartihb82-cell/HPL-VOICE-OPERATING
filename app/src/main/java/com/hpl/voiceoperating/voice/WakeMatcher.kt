package com.hpl.voiceoperating.voice

import com.hpl.voiceoperating.utils.TextUtils

/**
 * Fuzzy comparison between what the offline recognizer heard and a trigger phrase.
 * The recognizer rarely spells a name exactly, so sounds are compared, not spelling.
 */
object WakeMatcher {
    val builtIn = listOf("हिमांशु", "हिमांशू", "हिमांशी", "हिम अंशु")

    private fun key(s: String): String =
        TextUtils.toLatin(TextUtils.normalize(s)).replace(" ", "").replace(Regex("(.)\\1+"), "$1")

    fun matches(heard: String, phrase: String): Boolean {
        val target = key(phrase)
        if (target.length < 3) return false
        val words = TextUtils.normalize(heard).split(" ").filter { it.isNotEmpty() && it != "unk" }.takeLast(14)
        val size = TextUtils.normalize(phrase).split(" ").size
        for (count in maxOf(1, size - 1)..size + 2) {
            for (start in 0..words.size - count) {
                val said = key(words.subList(start, start + count).joinToString(" "))
                if (said == target) return true
                if (target.length >= 5) {
                    val distance = TextUtils.levenshtein(said, target)
                    if (1.0 - distance.toDouble() / maxOf(said.length, target.length) >= 0.74) return true
                }
            }
        }
        return false
    }
}
