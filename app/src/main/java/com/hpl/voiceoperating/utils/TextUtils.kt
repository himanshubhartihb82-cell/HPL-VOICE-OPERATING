package com.hpl.voiceoperating.utils

/** Pure text helpers (no Android imports, covered by unit tests). */
object TextUtils {
    /** Unifies common Hindi spelling variants so one pattern matches all of them. */
    fun unify(s: String): String {
        var t = s.replace("़", "")          // nukta
            .replace('ँ', 'ं')          // chandrabindu -> anusvara
            .replace("क़", "क").replace("ख़", "ख").replace("ग़", "ग")
            .replace("ज़", "ज").replace("ड़", "ड").replace("ढ़", "ढ")
            .replace("फ़", "फ")
        for (d in 0..9) t = t.replace(('०' + d), ('0' + d))
        return t.replace(Regex("\\s+"), " ").trim()
    }

    /** Lower-case, punctuation removed. */
    fun normalize(s: String): String =
        unify(s.lowercase().replace(Regex("[.,!?;:\"'।|()\\[\\]{}\\-_]"), " "))

    private val consonants = mapOf(
        'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "n",
        'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh", 'ञ' to "n",
        'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n",
        'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
        'प' to "p", 'फ' to "f", 'ब' to "b", 'भ' to "bh", 'म' to "m",
        'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v", 'श' to "sh",
        'ष' to "sh", 'स' to "s", 'ह' to "h"
    )
    private val vowels = mapOf(
        'अ' to "a", 'आ' to "a", 'इ' to "i", 'ई' to "i", 'उ' to "u", 'ऊ' to "u",
        'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au", 'ऑ' to "o", 'ऍ' to "e", 'ऋ' to "ri"
    )
    private val matras = mapOf(
        'ा' to "a", 'ि' to "i", 'ी' to "i", 'ु' to "u", 'ू' to "u", 'े' to "e",
        'ै' to "ai", 'ो' to "o", 'ौ' to "au", 'ॉ' to "o", 'ॅ' to "e", 'ृ' to "ri"
    )

    /** Rough Devanagari to Latin transliteration, for matching names typed in English. */
    fun toLatin(s: String): String {
        val t = unify(s.lowercase())
        val out = StringBuilder()
        for (i in t.indices) {
            val c = t[i]
            val next = t.getOrNull(i + 1)
            val cons = consonants[c]
            when {
                cons != null -> {
                    out.append(cons)
                    val wordEnd = next == null || next == ' '
                    if (!wordEnd && next != '्' && next !in matras) out.append('a')
                }
                c in vowels -> out.append(vowels[c])
                c in matras -> out.append(matras[c])
                c == 'ं' -> out.append(if (next == 'प' || next == 'ब') "m" else "n")
                c == '्' || c == 'ः' -> Unit
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    /** Consonant skeleton: "व्हाट्सएप" and "WhatsApp" give the same value. */
    fun skeleton(s: String): String {
        var t = toLatin(s).replace("ph", "f").replace('w', 'v').replace('z', 'j')
            .replace("ck", "k").replace('q', 'k').replace(Regex("[^a-z0-9]"), "")
        t = t.replace(Regex("(.)\\1+"), "$1")
        if (t.isEmpty()) return t
        return t.first() + t.drop(1).replace(Regex("[aeiouyh]"), "")
    }

    fun levenshtein(a: String, b: String): Int {
        val row = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = row[0]
            row[0] = i
            for (j in 1..b.length) {
                val tmp = row[j]
                row[j] = minOf(row[j] + 1, row[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = tmp
            }
        }
        return row[b.length]
    }

    /** 0 = no match, 100 = exact. */
    fun matchScore(spoken: String, candidate: String): Int {
        val a = normalize(spoken)
        val b = normalize(candidate)
        if (a.isEmpty() || b.isEmpty()) return 0
        if (a == b) return 100
        val la = toLatin(a).replace(" ", "")
        val lb = toLatin(b).replace(" ", "")
        if (la == lb) return 95
        if (b.split(" ").contains(a) || toLatin(b).split(" ").contains(toLatin(a))) return 85
        if (la.length >= 3 && lb.startsWith(la)) return 80
        val sa = skeleton(a)
        if (sa.length >= 2 && sa == skeleton(b)) return 70
        val longest = maxOf(la.length, lb.length)
        if (longest >= 5 && 1.0 - levenshtein(la, lb).toDouble() / longest >= 0.75) return 60
        return 0
    }

    fun <T> best(spoken: String, items: List<T>, name: (T) -> String): T? =
        items.map { it to matchScore(spoken, name(it)) }
            .filter { it.second >= 60 }
            .maxByOrNull { it.second }?.first
}
