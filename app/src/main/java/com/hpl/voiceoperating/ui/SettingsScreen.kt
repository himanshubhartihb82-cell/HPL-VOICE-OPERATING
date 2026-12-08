package com.hpl.voiceoperating.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.hpl.voiceoperating.database.WakeWord
import com.hpl.voiceoperating.services.VoiceForegroundService
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val s = vm.settings
    val p = vm.graph.permissions
    var newWord by remember { mutableStateOf("") }
    var editingWord by remember { mutableStateOf(-1) }
    var key by remember { mutableStateOf(vm.graph.ai.apiKey) }
    var url by remember { mutableStateOf(s.aiUrl) }
    var model by remember { mutableStateOf(s.aiModel) }
    var saved by remember { mutableStateOf(false) }

    Page(vm, "Settings") {
        val tick = vm.resumeTick.intValue
        Panel {
            Heading("Assistant")
            SwitchRow("Assistant enable", s.assistantEnabled) {
                s.assistantEnabled = it
                if (!it) VoiceForegroundService.stop(context)
            }
            SwitchRow("Wake word / Background listening", s.wakeEnabled, "'हिमांशु' सुनता रहे (battery थोड़ी ज्यादा लगेगी)") {
                s.wakeEnabled = it
                vm.session.refresh()
            }
            SwitchRow("Continuous conversation", s.continuous) { s.continuous = it }
            SwitchRow("आवाज़ में जवाब", s.voiceResponse) { s.voiceResponse = it }
            SwitchRow("भाषा: English", s.language == "en", "बंद = हिंदी (Hinglish भी)") { s.language = if (it) "en" else "hi" }
            Text("Session timeout: ${s.timeoutSeconds} सेकंड")
            Slider(value = s.timeoutSeconds.toFloat(), onValueChange = { s.timeoutSeconds = it.roundToInt() }, valueRange = 10f..120f)
        }
        Panel {
            Heading("Wake words")
            Text("HIMANSHU (हिमांशु) — हमेशा उपलब्ध")
            s.customWakeWords.forEachIndexed { i, word ->
                SwitchRow(word.text, word.enabled) { on ->
                    s.customWakeWords = s.customWakeWords.mapIndexed { j, w -> if (i == j) w.copy(enabled = on) else w }
                    vm.session.refresh()
                }
                Row {
                    TextButton(onClick = { editingWord = i; newWord = word.text }) { Text("Edit") }
                    TextButton(onClick = {
                        s.customWakeWords = s.customWakeWords.filterIndexed { j, _ -> j != i }
                        editingWord = -1
                        vm.session.refresh()
                    }) { Text("Delete", color = Bad) }
                }
            }
            OutlinedTextField(newWord, { newWord = it }, label = { Text("Custom wake word (हिंदी में लिखें)") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                val text = newWord.replace("|", " ").replace("\n", " ").trim()
                if (text.isNotEmpty()) {
                    s.customWakeWords = if (editingWord in s.customWakeWords.indices) {
                        s.customWakeWords.mapIndexed { j, w -> if (j == editingWord) w.copy(text = text) else w }
                    } else {
                        s.customWakeWords + WakeWord(text, true)
                    }
                    newWord = ""
                    editingWord = -1
                    vm.session.refresh()
                }
            }) { Text(if (editingWord >= 0) "बदलें" else "जोड़ें") }
            Note("Offline model सिर्फ अपनी शब्दावली के हिंदी शब्द पहचानता है, जैसे: कंप्यूटर, दोस्त, सुनो।")
        }
        Panel {
            Heading("Microphone")
            Text("Permission: " + if (tick >= 0 && p.mic()) "✓ Allowed" else "✗ नहीं")
            Note("Background listening के समय notification हमेशा दिखती है, उसमें Stop button है।")
            Note("Speech: फोन की speech service आपकी आवाज़ अपने server पर भेज सकती है।")
            SwitchRow("On-device speech पसंद करें", s.preferOffline, "भाषा pack होने पर ही काम करेगा") { s.preferOffline = it }
            OutlinedButton(onClick = { vm.go(Screen.PERMISSIONS) }) { Text("सभी permissions") }
        }
        Panel {
            Heading("Accessibility")
            Text("Status: " + if (tick >= 0 && p.accessibility()) "✓ चालू" else "✗ बंद")
            Note("सिर्फ आपके command पर: Back, Home, scroll, click, text लिखना, screen पढ़ना। कोई data save या upload नहीं होता।")
            OutlinedButton(onClick = { openIntent(context, p.accessibilityIntent()) }) { Text("Accessibility settings") }
        }
        Panel {
            Heading("AI (optional)")
            SwitchRow("AI enable", s.aiEnabled) { s.aiEnabled = it }
            SwitchRow("Cloud AI consent", s.aiConsent, "Chat के सवाल, पिछले कुछ messages और न समझ आए commands आपके AI server को भेजे जाएँगे") {
                s.aiConsent = it
            }
            OutlinedTextField(url, { url = it; saved = false }, label = { Text("API URL (OpenAI compatible)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(model, { model = it; saved = false }, label = { Text("Model") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                key, { key = it; saved = false }, label = { Text("API key") },
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = {
                s.aiUrl = url.trim()
                s.aiModel = model.trim()
                vm.graph.ai.apiKey = key
                saved = true
            }) { Text(if (saved) "✓ Saved" else "Save") }
            Note("Default: Google Gemini. Key Google AI Studio से बनती है और फोन में encrypted रहती है।")
        }
        OutlinedButton(onClick = { vm.go(Screen.SECURITY) }, modifier = Modifier.fillMaxWidth()) { Text("Voice Security") }
        OutlinedButton(onClick = { vm.go(Screen.PRIVACY) }, modifier = Modifier.fillMaxWidth()) { Text("Privacy") }
        OutlinedButton(onClick = { vm.go(Screen.ABOUT) }, modifier = Modifier.fillMaxWidth()) { Text("About") }
    }
}
