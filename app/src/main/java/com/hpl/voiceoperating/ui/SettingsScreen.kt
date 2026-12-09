package com.hpl.voiceoperating.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hpl.voiceoperating.i18n.Strings
import kotlinx.coroutines.launch

private val speechLanguages = listOf(
    "hi-IN" to "हिन्दी / Hinglish", "en-IN" to "English (India)", "en-US" to "English (US)",
    "bn-IN" to "বাংলা", "mr-IN" to "मराठी", "gu-IN" to "ગુજરાતી", "ta-IN" to "தமிழ்", "te-IN" to "తెలుగు",
    "kn-IN" to "ಕನ್ನಡ", "ur-IN" to "اردو", "ar-SA" to "العربية", "es-ES" to "Español", "fr-FR" to "Français",
    "de-DE" to "Deutsch", "it-IT" to "Italiano", "pt-BR" to "Português", "ru-RU" to "Русский",
    "tr-TR" to "Türkçe", "id-ID" to "Indonesia", "zh-CN" to "中文", "ja-JP" to "日本語", "ko-KR" to "한국어"
)

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val s = vm.settings
    val scope = rememberCoroutineScope()
    var choosing by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    Heading(vm.t("settings"))
    Panel {
        Note(vm.t("app_language"))
        OutlinedButton(onClick = { choosing = "app" }, modifier = Modifier.fillMaxWidth()) {
            Text(Strings.languages.firstOrNull { it.first == s.appLanguage }?.second ?: s.appLanguage)
        }
        Note(vm.t("speech_language"))
        OutlinedButton(onClick = { choosing = "speech" }, modifier = Modifier.fillMaxWidth()) {
            Text(speechLanguages.firstOrNull { it.first == s.speechLanguage }?.second ?: s.speechLanguage)
        }
        Note(vm.t("language_note"))
    }
    Panel {
        Heading(vm.t("theme"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("system", "dark", "light").forEach { mode ->
                if (s.theme == mode) Button(onClick = {}, modifier = Modifier.weight(1f)) { Text(vm.t("th_$mode"), maxLines = 1) }
                else OutlinedButton(onClick = { s.theme = mode }, modifier = Modifier.weight(1f)) { Text(vm.t("th_$mode"), maxLines = 1) }
            }
        }
        Note(vm.t("color"))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Accents.forEachIndexed { index, pair ->
                val ring = if (s.accent == index) MaterialTheme.colorScheme.onSurface else pair.first
                Box(
                    Modifier.size(44.dp)
                        .background(Brush.linearGradient(listOf(pair.first, pair.second)), CircleShape)
                        .border(3.dp, ring, CircleShape)
                        .clickable { s.accent = index }
                )
            }
        }
    }
    Panel {
        SwitchRow(vm.t("wake"), s.wakeEnabled) { s.wakeEnabled = it; vm.session.refresh() }
        Note(vm.t("wake_help"))
        OutlinedButton(
            enabled = !busy && vm.graph.permissions.mic(),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                busy = true
                status = vm.t("teaching")
                scope.launch {
                    val heard = vm.session.teach()
                    if (heard.length < 3) {
                        status = vm.t("not_heard")
                    } else {
                        s.wakeWords = s.wakeWords + heard
                        status = vm.t("learned", heard)
                        vm.session.refresh()
                    }
                    busy = false
                }
            }
        ) { Text("🎤 " + vm.t("teach")) }
        if (status.isNotEmpty()) Text(status)
        s.wakeWords.forEach { word ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(word, Modifier.weight(1f))
                TextButton(onClick = { s.wakeWords = s.wakeWords - word; vm.session.refresh() }) { Text(vm.t("delete")) }
            }
        }
    }
    Panel {
        SwitchRow(vm.t("continuous"), s.continuous) { s.continuous = it }
        SwitchRow(vm.t("voice_reply"), s.voiceReply) { s.voiceReply = it }
        SwitchRow(vm.t("locked_calls"), s.lockedCalls) { s.lockedCalls = it }
        Note(vm.t("locked_note"))
    }
    OutlinedButton(onClick = { vm.showSetup.value = true }, modifier = Modifier.fillMaxWidth()) { Text(vm.t("setup")) }

    if (choosing == "app") {
        ChoiceDialog(vm.t("app_language"), Strings.languages, { choosing = "" }) {
            s.appLanguage = it
            choosing = ""
        }
    }
    if (choosing == "speech") {
        ChoiceDialog(vm.t("speech_language"), speechLanguages, { choosing = "" }) { tag ->
            choosing = ""
            vm.chooseSpeechLanguage(tag) {
                Toast.makeText(context, vm.t("pack_failed"), Toast.LENGTH_LONG).show()
            }
        }
    }
}
