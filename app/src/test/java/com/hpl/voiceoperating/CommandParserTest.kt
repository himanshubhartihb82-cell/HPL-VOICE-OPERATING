package com.hpl.voiceoperating

import com.hpl.voiceoperating.ai.CommandParser
import com.hpl.voiceoperating.models.CameraKind
import com.hpl.voiceoperating.models.InfoKind
import com.hpl.voiceoperating.models.LevelKind
import com.hpl.voiceoperating.models.NavKind
import com.hpl.voiceoperating.models.ScrollDir
import com.hpl.voiceoperating.models.TaskAction
import com.hpl.voiceoperating.utils.TextUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {
    private fun check(expected: TaskAction, vararg inputs: String) {
        for (i in inputs) assertEquals("input: $i", expected, CommandParser.parse(i))
    }

    @Test fun apps() {
        check(TaskAction.OpenApp("whatsapp"), "WhatsApp खोलो।", "WhatsApp open karo", "open WhatsApp")
        check(TaskAction.OpenApp("youtube"), "अब YouTube खोलो", "मुझे वीडियो देखना है", "वीडियो वाला ऐप खोलो")
        check(TaskAction.OpenApp("यूट्यूब"), "यूट्यूब चालू करो")
        check(TaskAction.OpenApp("settings"), "Settings खोलो")
        check(TaskAction.OpenApp("camera"), "Camera खोलो")
    }

    @Test fun device() {
        check(TaskAction.Volume(LevelKind.DOWN), "आवाज कम करो", "Volume कम करो।")
        check(TaskAction.Volume(LevelKind.UP), "Volume बढ़ाओ", "volume up")
        check(TaskAction.Volume(LevelKind.MAX), "Volume Maximum करो")
        check(TaskAction.Volume(LevelKind.MIN), "Volume Minimum करो")
        check(TaskAction.Brightness(LevelKind.SET, 50), "Brightness 50% करो")
        check(TaskAction.Brightness(LevelKind.UP), "Phone ki brightness badhao")
        check(TaskAction.Flashlight(true), "Flashlight चालू करो", "Torch on kar do")
        check(TaskAction.Flashlight(false), "Flashlight बंद करो", "टॉर्च बंद करो")
        check(TaskAction.Dnd(true), "DND चालू करो")
        check(TaskAction.Dnd(false), "DND बंद करो")
    }

    @Test fun information() {
        check(TaskAction.Info(InfoKind.BATTERY), "Battery कितनी है?", "Mujhe battery percentage batao", "मुझे बैटरी कितनी बची है बताओ")
        check(TaskAction.Info(InfoKind.CHARGING), "मेरा फोन चार्ज हो रहा है?")
        check(TaskAction.Info(InfoKind.TIME), "अभी कितना समय हुआ है?", "what time is it")
        check(TaskAction.Info(InfoKind.DATE), "आज कौन-सी तारीख है?")
        check(TaskAction.Info(InfoKind.DAY), "आज कौन-सा दिन है?")
    }

    @Test fun cameraAndNavigation() {
        check(TaskAction.Camera(CameraKind.PHOTO), "Photo खींचो", "take a photo")
        check(TaskAction.Camera(CameraKind.VIDEO_START), "Video Recording शुरू करो")
        check(TaskAction.Camera(CameraKind.VIDEO_STOP), "Video Recording बंद करो")
        check(TaskAction.Gallery(false), "Gallery खोलो", "Photos दिखाओ", "मेरी फोटो खोलो")
        check(TaskAction.Gallery(true), "Videos खोलो")
        check(TaskAction.Navigate(NavKind.BACK), "Back जाओ")
        check(TaskAction.Navigate(NavKind.HOME), "Home पर जाओ")
        check(TaskAction.Navigate(NavKind.RECENTS), "Recent Apps खोलो")
        check(TaskAction.Scroll(ScrollDir.UP), "ऊपर Scroll करो")
        check(TaskAction.Scroll(ScrollDir.LEFT), "बाएं Scroll करो")
    }

    @Test fun callAndMessage() {
        check(TaskAction.Call("Papa"), "Papa को Call करो")
        check(TaskAction.Call("Rahul"), "call Rahul")
        check(TaskAction.Message("Papa", "मैं घर आ रहा हूं", false), "Papa को Message भेजो कि मैं घर आ रहा हूँ।")
        check(TaskAction.Message("Papa", "मैं घर आ रहा हूं", true), "WhatsApp पर Papa को Message भेजो कि मैं घर आ रहा हूँ।")
        check(TaskAction.Message("Papa", "मैं घर आ रहा हूं", true), "Papa को WhatsApp Message भेजो कि मैं घर आ रहा हूँ।")
        check(TaskAction.Message("Rahul", "I am late", false), "send a message to Rahul that I am late")
    }

    @Test fun stopAndModes() {
        check(TaskAction.Stop, "Stop.", "Cancel", "अब Assistant बंद कर दो", "रुको")
        check(TaskAction.Mode("study"), "Study Mode चालू करो", "स्टडी मोड चालू करो")
        check(TaskAction.Mode("night"), "Night Mode चालू करो")
    }

    @Test fun multiStep() {
        assertEquals(
            listOf(TaskAction.YouTubeSearch("Motivational Videos")),
            CommandParser.parseAll("YouTube खोलो और Motivational Videos Search करो")
        )
        assertEquals(
            listOf(TaskAction.Flashlight(true), TaskAction.Volume(LevelKind.DOWN)),
            CommandParser.parseAll("torch चालू करो और आवाज कम करो")
        )
        assertEquals(1, CommandParser.parseAll("Papa को message भेजो कि मैं और राहुल आ रहे हैं").size)
        assertEquals(listOf(TaskAction.WebSearch("rock and roll")), CommandParser.parseAll("search rock and roll"))
    }

    @Test fun nameMatching() {
        assertTrue(TextUtils.matchScore("व्हाट्सएप", "WhatsApp") >= 60)
        assertTrue(TextUtils.matchScore("यूट्यूब", "YouTube") >= 60)
        assertTrue(TextUtils.matchScore("पापा", "Papa") >= 60)
        assertTrue(TextUtils.matchScore("मम्मी", "Mummy") >= 60)
        assertTrue(TextUtils.matchScore("राहुल", "Rahul Sharma") >= 60)
        assertEquals(0, TextUtils.matchScore("papa", "Chrome"))
    }

    @Test fun yesNo() {
        assertTrue(CommandParser.isYes("हाँ भेज दो"))
        assertTrue(CommandParser.isNo("नहीं मत भेजो"))
        assertTrue(!CommandParser.isYes("नहीं"))
    }
}
