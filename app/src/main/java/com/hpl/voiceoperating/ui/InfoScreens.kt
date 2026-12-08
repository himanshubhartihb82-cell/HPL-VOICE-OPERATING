package com.hpl.voiceoperating.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.hpl.voiceoperating.BuildConfig

@Composable
fun PrivacyScreen(vm: MainViewModel) {
    var status by remember { mutableStateOf("") }
    Page(vm, "Privacy") {
        Panel {
            Heading("Microphone")
            Text("Wake word फोन के अंदर पहचाना जाता है, audio save नहीं होता। सुनते समय notification दिखती है।")
        }
        Panel {
            Heading("Voice data")
            Text("Owner profile सिर्फ numbers के रूप में, Android Keystore से encrypted होकर फोन में रहता है।")
        }
        Panel {
            Heading("Privacy Policy")
            Text("यह app कोई analytics या ads नहीं रखता। Command history सिर्फ आपके फोन में रहती है। Commands पहचानने के लिए Android की speech service (अक्सर Google) इस्तेमाल होती है, जो audio अपने server पर भेज सकती है। AI चालू करके consent देने पर ही आपका text आपके चुने AI server को जाता है।")
        }
        OutlinedButton(onClick = { vm.graph.enrollment.reset(); status = "Voice data मिटा दिया" }, modifier = Modifier.fillMaxWidth()) {
            Text("Voice data साफ़ करें")
        }
        OutlinedButton(onClick = { vm.clearHistory(); vm.chat.clear(); status = "History मिटा दी" }, modifier = Modifier.fillMaxWidth()) {
            Text("Command history साफ़ करें")
        }
        if (status.isNotEmpty()) Text(status, color = Good)
    }
}

@Composable
fun AboutScreen(vm: MainViewModel) {
    Page(vm, "About") {
        Panel {
            Heading("HPL VOICE OPERATING")
            Text("Your Voice. Your Phone. Your Control.")
            Note("Version ${BuildConfig.VERSION_NAME} • ${BuildConfig.APPLICATION_ID}")
        }
        Panel {
            Heading("Android की सीमाएँ")
            Text("• PIN/Pattern lock को आवाज़ से नहीं खोला जा सकता।\n• कुछ फोन battery बचाने के लिए background service बंद कर देते हैं।\n• WhatsApp/SMS में आख़िरी Send आपको दबाना होता है।\n• हर app को Accessibility से पूरी तरह control नहीं किया जा सकता।")
        }
        Panel {
            Heading("Open source")
            Note("Offline speech: Vosk (Apache 2.0), alphacephei.com")
        }
    }
}
