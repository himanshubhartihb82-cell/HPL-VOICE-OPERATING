package com.hpl.voiceoperating

import com.hpl.voiceoperating.ai.CommandParser
import com.hpl.voiceoperating.models.CameraKind
import com.hpl.voiceoperating.models.InfoKind
import com.hpl.voiceoperating.models.LevelKind
import com.hpl.voiceoperating.models.MediaKind
import com.hpl.voiceoperating.models.NavKind
import com.hpl.voiceoperating.models.ScrollDir
import com.hpl.voiceoperating.models.TaskAction
import com.hpl.voiceoperating.utils.TextUtils
import com.hpl.voiceoperating.voice.WakeMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {
    private fun check(expected: TaskAction, vararg inputs: String) {
        for (i in inputs) assertEquals("input: $i", expected, CommandParser.parse(i))
    }

    @Test fun apps() {
        check(TaskAction.OpenApp("whatsapp"), "WhatsApp खोलो।", "WhatsApp open karo", "open WhatsApp", "Open the WhatsApp", "please open WhatsApp")
        check(TaskAction.OpenApp("youtube"), "अब YouTube खोलो", "मुझे वीडियो देखना है", "वीडियो वाला ऐप खोलो")
        check(TaskAction.OpenApp("यूट्यूब"), "यूट्यूब चालू करो")
        check(TaskAction.OpenApp("settings"), "Settings खोलो")
        check(TaskAction.OpenApp("camera"), "Camera खोलो")
    }

    @Test fun device() {
        check(TaskAction.Volume(LevelKind.DOWN), "आवाज कम करो", "Volume कम करो।", "turn down the volume", "reduce the volume", "lower the sound")
        check(TaskAction.Volume(LevelKind.UP), "Volume बढ़ाओ", "volume up", "turn up the volume", "increase the volume")
        check(TaskAction.Volume(LevelKind.MAX), "Volume Maximum करो")
        check(TaskAction.Brightness(LevelKind.SET, 50), "Brightness 50% करो")
        check(TaskAction.Brightness(LevelKind.UP), "Phone ki brightness badhao")
        check(TaskAction.Flashlight(true), "Flashlight चालू करो", "Torch on kar do", "Turn on the flashlight", "switch the torch on")
        check(TaskAction.Flashlight(false), "Flashlight बंद करो", "टॉर्च बंद करो", "turn off the torch")
        check(TaskAction.Dnd(true), "DND चालू करो")
        check(TaskAction.Dnd(false), "DND बंद करो")
    }

    @Test fun phoneControl() {
        check(TaskAction.Unlock, "फोन अनलॉक करो", "unlock my phone", "लॉक खोलो", "unlock")
        check(TaskAction.LockPhone, "फोन लॉक करो", "lock the phone", "screen band karo")
        check(TaskAction.Screenshot, "screenshot lo", "स्क्रीनशॉट लो", "take a screenshot")
        check(TaskAction.Connectivity(false), "wifi on karo", "वाईफाई बंद करो")
        check(TaskAction.Connectivity(true), "bluetooth चालू करो")
        check(TaskAction.Alarm(6, 30), "set alarm for 6:30")
        check(TaskAction.Alarm(19, 0), "शाम 7 बजे का अलार्म लगाओ")
        check(TaskAction.Timer(300), "5 minute का timer लगाओ", "set a timer for 5 minutes")
        check(TaskAction.Media(MediaKind.PLAY), "गाना चलाओ", "play music")
        check(TaskAction.Media(MediaKind.NEXT), "अगला गाना", "next song")
        check(TaskAction.Media(MediaKind.PAUSE), "गाना बंद करो", "pause the music")
        check(TaskAction.YouTubeSearch("kesariya song"), "kesariya gana chalao")
    }

    @Test fun information() {
        check(TaskAction.Info(InfoKind.BATTERY), "Battery कितनी है?", "Mujhe battery percentage batao", "मुझे बैटरी कितनी बची है बताओ")
        check(TaskAction.Info(InfoKind.CHARGING), "मेरा फोन चार्ज हो रहा है?")
        check(TaskAction.Info(InfoKind.TIME), "अभी कितना समय हुआ है?", "what time is it", "What is the time")
        check(TaskAction.Info(InfoKind.DATE), "आज कौन-सी तारीख है?")
        check(TaskAction.Info(InfoKind.DAY), "आज कौन-सा दिन है?")
    }

    @Test fun cameraAndNavigation() {
        check(TaskAction.Camera(CameraKind.PHOTO), "Photo खींचो", "take a photo")
        check(TaskAction.Camera(CameraKind.VIDEO_START), "Video Recording शुरू करो")
        check(TaskAction.Camera(CameraKind.VIDEO_STOP), "Video Recording बंद करो")
        check(TaskAction.Gallery(false), "Gallery खोलो", "Photos दिखाओ", "मेरी फोटो खोलो")
        check(TaskAction.Gallery(true), "Videos खोलो")
        check(TaskAction.Navigate(NavKind.BACK), "Back जाओ", "go back")
        check(TaskAction.Navigate(NavKind.HOME), "Home पर जाओ")
        check(TaskAction.Navigate(NavKind.RECENTS), "Recent Apps खोलो")
        check(TaskAction.Scroll(ScrollDir.UP), "ऊपर Scroll करो")
        check(TaskAction.Scroll(ScrollDir.LEFT), "बाएं Scroll करो")
    }

    @Test fun callAndMessage() {
        check(TaskAction.Call("Papa"), "Papa को Call करो")
        check(TaskAction.Call("Rahul"), "call Rahul", "make a phone call to Rahul")
        check(TaskAction.Call("father"), "Call my father")
        check(TaskAction.Message("Papa", "मैं घर आ रहा हूं", false), "Papa को Message भेजो कि मैं घर आ रहा हूँ।")
        check(TaskAction.Message("Papa", "मैं घर आ रहा हूं", true), "WhatsApp पर Papa को Message भेजो कि मैं घर आ रहा हूँ।")
        check(TaskAction.Message("Rahul", "I am late", false), "send a message to Rahul that I am late")
    }

    @Test fun stopAndMultiStep() {
        check(TaskAction.Stop, "Stop.", "Cancel", "अब Assistant बंद कर दो", "रुको")
        assertEquals(listOf(TaskAction.YouTubeSearch("Motivational Videos")),
            CommandParser.parseAll("YouTube खोलो और Motivational Videos Search करो"))
        assertEquals(listOf(TaskAction.Flashlight(true), TaskAction.Volume(LevelKind.DOWN)),
            CommandParser.parseAll("torch चालू करो और आवाज कम करो"))
        assertEquals(1, CommandParser.parseAll("Papa को message भेजो कि मैं और राहुल आ रहे हैं").size)
    }

    @Test fun nameMatching() {
        assertTrue(TextUtils.matchScore("व्हाट्सएप", "WhatsApp") >= 60)
        assertTrue(TextUtils.matchScore("यूट्यूब", "YouTube") >= 60)
        assertTrue(TextUtils.matchScore("पापा", "Papa") >= 60)
        assertTrue(TextUtils.matchScore("मम्मी", "Mummy") >= 60)
        assertEquals(0, TextUtils.matchScore("papa", "Chrome"))
    }

    @Test fun wakeWord() {
        for (heard in listOf("हिमांशु", "हिमांशू", "हिम आंसू", "अरे हिमांशु सुनो", "हिमानशु", "himanshu"))
            assertTrue("should wake: $heard", WakeMatcher.matches(heard, "हिमांशु"))
        for (heard in listOf("", "हिमाचल", "विमान", "इंसान", "आज मौसम अच्छा है", "हिम"))
            assertTrue("should not wake: $heard", !WakeMatcher.matches(heard, "हिमांशु"))
        assertTrue(WakeMatcher.matches("बत्ती जला दो", "बत्ती जलाओ"))
        assertTrue(!WakeMatcher.matches("खाना खा लो", "बत्ती जलाओ"))
    }

    @Test fun yesNo() {
        assertTrue(CommandParser.isYes("हाँ भेज दो"))
        assertTrue(CommandParser.isNo("नहीं मत भेजो"))
        assertTrue(!CommandParser.isYes("नहीं"))
    }
}
