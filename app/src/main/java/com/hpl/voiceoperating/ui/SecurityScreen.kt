package com.hpl.voiceoperating.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun VoiceEnrollmentScreen(vm: MainViewModel) {
    val enrollment = vm.graph.enrollment
    val scope = rememberCoroutineScope()
    var index by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("शांत जगह में, सामान्य आवाज़ में बोलें।") }
    var done by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) { enrollment.restart() }

    Page(vm, "Voice Enrollment") {
        if (!vm.graph.speaker.available()) {
            Panel { Text("इस APK में speaker model नहीं है, इसलिए voice verification उपलब्ध नहीं। Private commands PIN/fingerprint से चलेंगे।") }
            return@Page
        }
        if (done) {
            Panel { Text("✓ आपकी voice profile save हो गई।", color = Good) }
            Button(onClick = { vm.back() }, modifier = Modifier.fillMaxWidth()) { Text("ठीक है") }
            return@Page
        }
        Panel {
            Heading("Sample ${index + 1} / ${enrollment.phrases.size}")
            Text(enrollment.phrases[index])
            Note(status)
        }
        Button(
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (!vm.graph.permissions.mic()) {
                    permission.launch(Manifest.permission.RECORD_AUDIO)
                } else {
                    busy = true
                    status = "रिकॉर्ड हो रहा है… अभी वाक्य बोलें"
                    scope.launch {
                        try {
                            val sample = vm.session.withMicrophone { vm.graph.speaker.capture(6) }
                            if (sample == null) {
                                status = "आवाज़ साफ़ नहीं मिली, दोबारा बोलें।"
                            } else if (enrollment.add(sample)) {
                                done = true
                            } else {
                                index = enrollment.sampleCount
                                status = "अच्छा! अगला वाक्य।"
                            }
                        } finally {
                            busy = false
                        }
                    }
                }
            }
        ) { Text(if (busy) "सुन रहा हूँ…" else "● Record (6 सेकंड)") }
        Note("Audio save या upload नहीं होता; सिर्फ आवाज़ का गणितीय profile encrypted रूप में फोन में रहता है।")
    }
}

@Composable
fun SecurityScreen(vm: MainViewModel) {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    var version by remember { mutableStateOf(0) }
    val enrolled = remember(version, vm.screen) { vm.graph.enrollment.profile() != null }

    Page(vm, "Voice Security") {
        Panel {
            Heading("Owner voice")
            Text(if (enrolled) "✓ Voice profile मौजूद है" else "अभी आवाज़ enroll नहीं हुई", color = if (enrolled) Good else Muted)
            Button(onClick = { vm.go(Screen.ENROLLMENT) }, modifier = Modifier.fillMaxWidth()) { Text("Voice samples record करें") }
            OutlinedButton(
                enabled = enrolled && vm.graph.speaker.available(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (!vm.graph.permissions.mic()) {
                        status = "पहले Microphone permission दें।"
                    } else {
                        status = "5 सेकंड तक बोलें…"
                        scope.launch {
                            val sample = vm.session.withMicrophone { vm.graph.speaker.capture(5) }
                            status = if (sample == null) {
                                "आवाज़ साफ़ नहीं मिली।"
                            } else {
                                val score = vm.graph.enrollment.score(sample)
                                val match = if (score >= vm.settings.voiceThreshold) "✓ Match" else "✗ Match नहीं"
                                "$match (score ${String.format(Locale.US, "%.2f", score)})"
                            }
                        }
                    }
                }
            ) { Text("Voice recognition test करें") }
            if (status.isNotEmpty()) Text(status)
            OutlinedButton(onClick = { vm.graph.enrollment.reset(); version++ }, modifier = Modifier.fillMaxWidth()) {
                Text("Voice profile reset करें", color = Bad)
            }
        }
        Panel {
            SwitchRow("Private commands चालू", vm.settings.privateCommands, "बंद होने पर private commands बिल्कुल नहीं चलेंगे") {
                vm.settings.privateCommands = it
            }
            SwitchRow("PIN / Fingerprint विकल्प", vm.settings.deviceAuthFallback, "आवाज़ match न होने पर") {
                vm.settings.deviceAuthFallback = it
            }
            Note(if (vm.graph.auth.available()) "✓ Screen lock मौजूद है" else "फोन में screen lock सेट करें, तभी PIN/Fingerprint चलेगा")
            Text("सख़्ती: ${String.format(Locale.US, "%.2f", vm.settings.voiceThreshold)}")
            Slider(value = vm.settings.voiceThreshold, onValueChange = { vm.settings.voiceThreshold = it }, valueRange = 0.3f..0.8f)
            Note("Test के score देखकर सेट करें: आपका score इससे ऊपर और दूसरों का नीचे होना चाहिए।")
        }
        Note("Voice verification पूरी सुरक्षा नहीं है। Recording या नकल से धोखा हो सकता है।")
    }
}
