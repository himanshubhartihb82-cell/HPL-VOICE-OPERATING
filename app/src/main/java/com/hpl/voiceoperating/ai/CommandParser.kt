package com.hpl.voiceoperating.ai

import com.hpl.voiceoperating.models.CameraKind
import com.hpl.voiceoperating.models.InfoKind
import com.hpl.voiceoperating.models.LevelKind
import com.hpl.voiceoperating.models.MediaKind
import com.hpl.voiceoperating.models.NavKind
import com.hpl.voiceoperating.models.ScrollDir
import com.hpl.voiceoperating.models.TaskAction
import com.hpl.voiceoperating.utils.TextUtils

/**
 * On-device rule based parser for Hindi, English and Hinglish.
 * Pure Kotlin so that it can be unit tested without a phone.
 */
object CommandParser {

    private fun rx(p: String) = Regex(TextUtils.unify(p), RegexOption.IGNORE_CASE)

    private fun String.hasAny(vararg words: String): Boolean =
        words.any { this.contains(TextUtils.unify(it)) }

    /** Whole-word match, safe for Devanagari (where \b does not work). */
    private fun String.hasWord(vararg words: String): Boolean {
        val padded = " $this "
        return words.any { padded.contains(" ${TextUtils.unify(it)} ") }
    }

    private val whatsAppWords = arrayOf(
        "whatsapp", "whats app", "व्हाट्सएप", "व्हाट्सऐप", "व्हाट्सप", "वॉट्सऐप", "वॉट्सएप", "वाट्सएप", "वाट्सऐप"
    )
    private const val WA = "(?:whatsapp|whats app|व्हाट्सएप|व्हाट्सऐप|वॉट्सऐप|वॉट्सएप|वाट्सएप|वाट्सऐप)"
    private const val MSG = "(?:message|massage|msg|sms|text|मैसेज|मेसेज|मैसिज|संदेश|एसएमएस)"
    private const val SEND = "(?:भेज दो|भेज दें|भेजो|भेजें|भेजिए|भेजना|कर दो|करो|करें|लिखो|bhej do|bhejo|bheje|bhejiye|kar do|karo|likho|send karo)"
    private const val THAT = "(?:कि|की|ki|that|saying)"

    private val messageHindi = rx(
        "^(?:(?:$WA) (?:पर|पे|par|pe) )?(.+?) (?:को|ko) (?:(?:$WA) (?:पर |पे |par |pe )?)?(?:एक |ek )?$MSG(?: $SEND)?(?: $THAT)?(?: (.+))?$"
    )
    private val messageEnglish = rx(
        "^(?:please )?send (?:a |an )?(?:$WA )?(?:$MSG )?to (.+?)(?: on $WA)?(?: (?:that|saying) (.+))?$"
    )
    private val messageShort = rx("^(?:please )?(?:message|text|$WA) (.+?) (?:that|saying) (.+)$")

    private val callHindi = rx("^(.+?) (?:को|ko) (?:एक |ek )?(?:call|कॉल|काल|फोन|phone)(?: (?:करो|करें|कीजिए|करना|कर दो|लगाओ|लगा दो|मिलाओ|karo|kar do|lagao|laga do|milao))?$")
    private val callEnglish = rx("^(?:please )?(?:make a (?:phone )?call to|call|dial|ring|कॉल) (?:to )?(?:my )?(.+)$")

    private fun clean(s: String): String =
        TextUtils.unify(s.replace(Regex("[!?।\"]"), " ").replace(Regex("[.,]+(?=\\s|$)"), " "))

    private val leading = listOf(
        "अब", "ab", "now", "please", "प्लीज", "जरा", "zara", "ok", "okay", "ओके", "अच्छा", "achha",
        "मुझे", "mujhe", "can you", "could you", "himanshu", "हिमांशु"
    ).map { TextUtils.unify(it) }

    private fun stripFillers(s: String): String {
        var t = s
        while (true) {
            val f = leading.firstOrNull { t.lowercase().startsWith("$it ") } ?: return t
            t = t.substring(f.length + 1).trim()
        }
    }

    fun isYes(text: String): Boolean {
        val t = TextUtils.normalize(text)
        if (isNo(text)) return false
        return t.hasWord("हां", "हा", "जी", "yes", "haan", "han", "ha", "yeah", "ok", "okay", "ओके", "भेजो", "भेज", "bhejo", "send", "confirm", "करो", "karo", "sure", "बिल्कुल")
    }

    fun isNo(text: String): Boolean =
        TextUtils.normalize(text).hasWord("नहीं", "नही", "ना", "मत", "no", "nahi", "nahin", "mat", "cancel", "कैंसल", "stop", "रुको", "don t", "dont")

    private fun message(text: String): TaskAction? {
        val whatsApp = TextUtils.normalize(text).hasAny(*whatsAppWords)
        for (r in listOf(messageHindi, messageEnglish, messageShort)) {
            val m = r.find(text) ?: continue
            val who = m.groupValues[1].trim()
            if (who.isEmpty()) continue
            return TaskAction.Message(who, m.groupValues.getOrElse(2) { "" }.trim(), whatsApp)
        }
        return null
    }

    /** Splits "open X and search Y" style requests into several actions. */
    fun parseAll(input: String): List<TaskAction> {
        val whole = parse(input)
        // Never cut a dictated message in half.
        if (whole is TaskAction.Message) return listOf(whole)
        val parts = clean(input)
            .split(rx(" (?:और फिर|और उसके बाद|उसके बाद|और|फिर|and then|and|then|aur phir|aur|phir) "))
            .map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size < 2) return listOf(whole)
        val actions = parts.map { parse(it) }
        if (actions.any { it is TaskAction.Unknown }) return listOf(whole)
        return merge(actions)
    }

    private fun merge(actions: List<TaskAction>): List<TaskAction> {
        val out = mutableListOf<TaskAction>()
        for (a in actions) {
            val prev = out.lastOrNull()
            if (a is TaskAction.WebSearch && prev is TaskAction.OpenApp) {
                val app = TextUtils.skeleton(prev.name)
                if (app == TextUtils.skeleton("youtube")) {
                    out[out.lastIndex] = TaskAction.YouTubeSearch(a.query); continue
                }
                if (app == TextUtils.skeleton("chrome") || app == TextUtils.skeleton("google")) {
                    out[out.lastIndex] = a; continue
                }
            }
            out.add(a)
        }
        return out
    }

    fun parse(input: String): TaskAction {
        val text = plainEnglish(stripFillers(clean(input)))
        val t = plainEnglish(stripFillers(TextUtils.normalize(input)))
        if (t.isEmpty()) return TaskAction.Unknown(input)

        message(text)?.let { return it }

        (callHindi.find(text) ?: callEnglish.find(text))?.let {
            return TaskAction.Call(it.groupValues[1].trim())
        }

        if (isStop(t)) return TaskAction.Stop
        phone(t)?.let { return it }
        search(text)?.let { return it }

        val off = t.hasWord("बंद", "band", "off", "ऑफ", "बुझा", "बुझाओ", "bujhao", "disable", "stop", "हटाओ")

        if (t.hasAny("torch", "flashlight", "flash light", "टॉर्च", "टार्च", "फ्लैशलाइट", "फ्लैश लाइट"))
            return TaskAction.Flashlight(!off)

        if (t.hasWord("dnd", "डीएनडी") || t.hasAny("do not disturb", "डू नॉट डिस्टर्ब"))
            return TaskAction.Dnd(!off)

        if (t.hasAny("brightness", "ब्राइटनेस", "रोशनी", "चमक"))
            level(t)?.let { return TaskAction.Brightness(it.first, it.second) }

        if (t.hasAny("volume", "वॉल्यूम", "वोल्यूम", "आवाज", "awaz", "awaaz", "sound", "साउंड") || t.hasWord("mute", "unmute", "म्यूट"))
            level(t)?.let { return TaskAction.Volume(it.first, it.second) }

        if (t.hasAny("battery", "बैटरी", "charging", "चार्जिंग") || t.hasAny("चार्ज हो", "charge ho")) {
            val charging = t.hasAny("charging", "चार्जिंग", "चार्ज हो", "charge ho")
            return TaskAction.Info(if (charging) InfoKind.CHARGING else InfoKind.BATTERY)
        }

        if (t.hasAny("video dekhna", "वीडियो देखना", "वीडियो देखनी", "watch video", "watch a video", "वीडियो वाला", "video wala"))
            return TaskAction.OpenApp("youtube")

        info(t)?.let { return it }
        cameraOrGallery(t)?.let { return it }
        navigation(t)?.let { return it }

        if (t.hasAny("read screen", "read the screen", "स्क्रीन पढ़", "screen padho", "screen padh"))
            return TaskAction.ReadScreen

        rx("^(?:click|tap|press)(?: on)? (.+)$").find(text)?.let { return TaskAction.Click(it.groupValues[1]) }
        rx("^(.+?) (?:पर |पे |par |pe )?(?:क्लिक|टैप|click|tap) (?:करो|करें|कर दो|karo|kar do)$").find(text)
            ?.let { return TaskAction.Click(it.groupValues[1]) }
        rx("^(?:type|टाइप करो|type karo) (.+)$").find(text)?.let { return TaskAction.TypeText(it.groupValues[1]) }
        rx("^(.+?) (?:टाइप करो|टाइप कर दो|type karo|type kar do)$").find(text)?.let { return TaskAction.TypeText(it.groupValues[1]) }

        if (t.hasWord("help", "मदद") || t.hasAny("what can you do", "क्या कर सकते", "kya kar sakte"))
            return TaskAction.Help

        openApp(text)?.let { return it }
        return TaskAction.Unknown(input)
    }

    /** Turns polite or translated English into the short forms the rules below expect. */
    private fun plainEnglish(s: String): String = s
        .replace(rx("^(?:please |can you |could you |would you |i want to |i want you to )+"), "")
        .replace(rx("^(?:turn|switch) (on|off|up|down) (?:the |my )?(.+)$"), "$2 $1")
        .replace(rx("^(?:turn|switch) (?:the |my )?(.+) (on|off|up|down)$"), "$1 $2")
        .replace(rx(" please$"), "")
        .trim()

    /** Lock, screenshot, media, alarm, timer and connectivity commands. */
    private fun phone(t: String): TaskAction? {
        if (t.hasWord("unlock", "अनलॉक") || t.hasAny("lock खोल", "लॉक खोल", "lock khol", "lock हटा", "लॉक हटा"))
            return TaskAction.Unlock
        if (t.hasAny("screenshot", "screen shot", "स्क्रीनशॉट", "स्क्रीन शॉट")) return TaskAction.Screenshot
        val lockWord = t.hasWord("lock", "लॉक")
        if (lockWord && t.hasAny("phone", "फोन", "screen", "स्क्रीन", "mobile", "मोबाइल")) return TaskAction.LockPhone
        if (t.hasAny("screen off", "स्क्रीन बंद", "screen band")) return TaskAction.LockPhone
        if (t.hasAny("quick settings", "क्विक सेटिंग", "control panel", "कंट्रोल पैनल")) return TaskAction.QuickSettings

        val toggles = t.hasWord("on", "off", "ऑन", "ऑफ", "चालू", "बंद", "chalu", "band", "settings", "सेटिंग", "enable", "disable")
        if (toggles && (t.hasAny("wifi", "wi fi", "वाईफाई", "वाई फाई") || t.hasWord("internet", "इंटरनेट", "data", "डेटा")))
            return TaskAction.Connectivity(false)
        if (toggles && t.hasAny("bluetooth", "ब्लूटूथ")) return TaskAction.Connectivity(true)

        if (t.hasAny("alarm", "अलार्म")) alarm(t)?.let { return it }
        if (t.hasAny("timer", "टाइमर")) timer(t)?.let { return it }
        return media(t)
    }

    private fun alarm(t: String): TaskAction? {
        val m = Regex("(\\d{1,2})(?:[ :](\\d{2}))?").find(t) ?: return null
        var hour = m.groupValues[1].toInt()
        val minute = m.groupValues[2].toIntOrNull() ?: 0
        val evening = t.hasAny("pm", "p m", "शाम", "रात", "दोपहर", "shaam", "sham", "raat", "evening", "night", "afternoon")
        if (evening && hour < 12) hour += 12
        if (!evening && hour == 12 && t.hasAny("am", "सुबह")) hour = 0
        return if (hour in 0..23 && minute in 0..59) TaskAction.Alarm(hour, minute) else null
    }

    private fun timer(t: String): TaskAction? {
        val n = Regex("(\\d{1,4})").find(t)?.value?.toInt() ?: return null
        val unit = when {
            t.hasAny("second", "सेकंड", "सेकेंड") -> 1
            t.hasAny("hour", "घंटे", "घंटा", "ghante", "ghanta") -> 3600
            else -> 60
        }
        return TaskAction.Timer(n * unit)
    }

    private val songWords = listOf("गाना", "गाने", "गीत", "song", "songs", "gana", "gaana", "gaane", "music", "म्यूजिक", "संगीत", "track")

    private fun media(t: String): TaskAction? {
        val words = t.split(" ")
        val songs = songWords.map { TextUtils.unify(it) }
        if (words.none { it in songs }) return null
        if (t.hasWord("next", "अगला", "agla", "नेक्स्ट", "skip")) return TaskAction.Media(MediaKind.NEXT)
        if (t.hasWord("previous", "पिछला", "pichla", "प्रीवियस")) return TaskAction.Media(MediaKind.PREVIOUS)
        if (t.hasWord("pause", "stop", "रोको", "roko", "बंद", "band", "पॉज")) return TaskAction.Media(MediaKind.PAUSE)
        if (!t.hasWord("play", "चलाओ", "बजाओ", "सुनाओ", "chalao", "bajao", "sunao", "resume", "प्ले", "शुरू")) return null
        val filler = listOf("play", "चलाओ", "बजाओ", "सुनाओ", "chalao", "bajao", "sunao", "resume", "प्ले", "शुरू", "करो", "karo",
            "a", "the", "some", "कोई", "एक", "ek", "koi", "my", "मेरा", "का", "के", "ka", "ke").map { TextUtils.unify(it) }
        val rest = words.filter { it !in songs && it !in filler }
        return if (rest.isEmpty()) TaskAction.Media(MediaKind.PLAY)
        else TaskAction.YouTubeSearch(rest.joinToString(" ") + " song")
    }

    private fun isStop(t: String): Boolean {
        val exact = listOf(
            "stop", "stop it", "pause", "cancel", "bye", "goodbye", "exit", "स्टॉप", "पॉज", "कैंसल",
            "रुको", "रुक जाओ", "बस", "बस करो", "चुप", "चुप रहो", "बंद करो", "बंद हो जाओ",
            "ruko", "ruk jao", "bas", "bas karo", "band karo", "band ho jao", "chup"
        ).map { TextUtils.unify(it) }
        if (t in exact) return true
        return t.hasAny("assistant", "असिस्टेंट") && t.hasWord("बंद", "band", "stop", "off", "close")
    }

    private fun search(text: String): TaskAction? {
        val yt = "(?:youtube|you tube|यूट्यूब|यू ट्यूब)"
        val google = "(?:google|chrome|गूगल|क्रोम|internet|इंटरनेट)"
        val on = "(?:पर|पे|में|par|pe|mein|me)"
        val find = "(?:search|सर्च|खोजो|ढूंढो|dhundo|khojo)"
        val tail = "(?:$find(?: (?:करो|करें|कर दो|karo|kar do))?|चलाओ|दिखाओ|chalao|dikhao|देखना है|देखनी है|dekhna hai|play karo)"

        rx("^$yt $on (.+?) $tail$").find(text)?.let { return TaskAction.YouTubeSearch(it.groupValues[1]) }
        rx("^(?:search|play|find) (?:for )?(.+?) (?:on|in) $yt$").find(text)?.let { return TaskAction.YouTubeSearch(it.groupValues[1]) }
        rx("^(?:search|find) (?:on )?$yt (?:for )?(.+)$").find(text)?.let { return TaskAction.YouTubeSearch(it.groupValues[1]) }
        rx("^$google $on (.+?) $tail$").find(text)?.let { return TaskAction.WebSearch(it.groupValues[1]) }
        rx("^(?:search|find|google) (?:for )?(.+?)(?: (?:on|in) $google)?$").find(text)?.let { return TaskAction.WebSearch(it.groupValues[1]) }
        rx("^(.+?) $find(?: (?:करो|करें|कर दो|karo|kar do))?$").find(text)?.let { return TaskAction.WebSearch(it.groupValues[1]) }
        return null
    }

    private fun level(t: String): Pair<LevelKind, Int>? {
        val percent = Regex("(\\d{1,3})").find(t)?.value?.toInt()?.coerceIn(0, 100)
        return when {
            t.hasWord("unmute", "अनम्यूट") -> LevelKind.UP to -1
            t.hasWord("mute", "म्यूट", "silent", "साइलेंट") -> LevelKind.MUTE to -1
            percent != null -> LevelKind.SET to percent
            t.hasAny("maximum", "मैक्सिमम", "सबसे ज्यादा", "सबसे तेज") || t.hasWord("max", "full", "फुल", "पूरी", "पूरा", "puri") -> LevelKind.MAX to -1
            t.hasAny("minimum", "मिनिमम", "सबसे कम") || t.hasWord("min") -> LevelKind.MIN to -1
            t.hasAny("बढ़ा", "badha", "badhao", "increase", "raise", "ज्यादा", "zyada", "तेज", "tez") || t.hasWord("up", "अप") -> LevelKind.UP to -1
            t.hasAny("घटा", "ghata", "decrease", "reduce", "धीमी", "धीमा", "dheere", "धीरे") || t.hasWord("कम", "kam", "down", "डाउन", "low", "lower") -> LevelKind.DOWN to -1
            else -> null
        }
    }

    private fun info(t: String): TaskAction? {
        val asks = t.hasAny("बताओ", "बताइए", "क्या", "कितन", "कौन", "batao", "kya", "kitn", "kaun", "what", "tell", "which")
        if (t.hasAny("तारीख", "tarikh", "tareekh") || (asks && t.hasWord("date", "डेट")))
            return TaskAction.Info(InfoKind.DATE)
        if (asks && t.hasAny("कितने बजे", "kitne baje")) return TaskAction.Info(InfoKind.TIME)
        if (asks && t.hasWord("time", "टाइम", "समय", "samay")) return TaskAction.Info(InfoKind.TIME)
        if (asks && t.hasWord("day", "दिन", "din", "वार")) return TaskAction.Info(InfoKind.DAY)
        return null
    }

    private fun cameraOrGallery(t: String): TaskAction? {
        val photo = t.hasAny("photo", "फोटो", "picture", "तस्वीर", "selfie", "सेल्फी")
        val video = t.hasAny("video", "वीडियो", "विडियो")
        val recording = t.hasAny("recording", "रिकॉर्ड", "रिकार्ड", "record")
        if (recording && (video || t.hasAny("recording", "रिकॉर्डिंग"))) {
            val stop = t.hasWord("बंद", "band", "stop", "रोको", "roko", "off")
            return TaskAction.Camera(if (stop) CameraKind.VIDEO_STOP else CameraKind.VIDEO_START)
        }
        if (photo && (t.hasAny("खींच", "खिंच", "khinch", "kheech", "khich", "लो", "capture", "click") && !t.hasAny("खोलो", "दिखाओ") || t.hasAny("take a", "take photo", "take picture", "take selfie")))
            return TaskAction.Camera(CameraKind.PHOTO)
        if (t.hasAny("gallery", "गैलरी")) return TaskAction.Gallery(false)
        val show = t.hasAny("खोलो", "खोल दो", "दिखाओ", "kholo", "dikhao", "open", "show")
        if (show && (t.hasWord("photos", "फोटोज", "फोटो", "photo", "pictures"))) return TaskAction.Gallery(false)
        if (show && (t.hasWord("videos", "वीडियोस", "वीडियोज", "वीडियो", "विडियो"))) return TaskAction.Gallery(true)
        return null
    }

    private fun navigation(t: String): TaskAction? {
        if (t.hasAny("scroll", "स्क्रॉल", "स्क्रोल", "swipe", "स्वाइप")) {
            val dir = when {
                t.hasAny("ऊपर", "upar") || t.hasWord("up", "अप") -> ScrollDir.UP
                t.hasAny("दाएं", "दाये", "दायें", "daaye", "dayen", "right", "राइट") -> ScrollDir.RIGHT
                t.hasAny("बाएं", "बाये", "बायें", "baaye", "bayen", "left", "लेफ्ट") -> ScrollDir.LEFT
                else -> ScrollDir.DOWN
            }
            return TaskAction.Scroll(dir)
        }
        if (t.hasAny("recent app", "recents", "रीसेंट", "रिसेंट")) return TaskAction.Navigate(NavKind.RECENTS)
        if (t.hasAny("notification", "नोटिफिकेशन")) return TaskAction.Navigate(NavKind.NOTIFICATIONS)
        if (t in listOf("back", "go back", "बैक") || t.hasAny("back जाओ", "बैक जाओ", "back jao", "पीछे जाओ", "peeche jao", "piche jao", "वापस जाओ", "wapas jao"))
            return TaskAction.Navigate(NavKind.BACK)
        if (t in listOf("home", "go home", "होम") || t.hasAny("home पर", "होम पर", "home par", "home screen", "होम स्क्रीन", "go to home", "home jao", "होम जाओ"))
            return TaskAction.Navigate(NavKind.HOME)
        return null
    }

    private fun openApp(text: String): TaskAction? {
        val verbs = "(?:खोलो|खोलें|खोलिए|खोल दो|खोल|चालू करो|चालू कर दो|ओपन करो|ओपन कर दो|ओपन|चलाओ|स्टार्ट करो|open karo|open kar do|open|kholo|khol do|chalu karo|chalao|start karo)"
        val raw = rx("^(.+?) $verbs$").find(text)?.groupValues?.get(1)
            ?: rx("^(?:open|launch|start|ओपन) (.+)$").find(text)?.groupValues?.get(1)
            ?: return null
        var name = " ${TextUtils.normalize(raw)} "
        for (f in listOf("मेरा", "मेरी", "मेरे", "mera", "meri", "my", "the", "app", "application", "ऐप", "एप", "को", "ko"))
            name = name.replace(" ${TextUtils.unify(f)} ", " ")
        name = name.trim()
        return if (name.isEmpty()) null else TaskAction.OpenApp(name)
    }
}
