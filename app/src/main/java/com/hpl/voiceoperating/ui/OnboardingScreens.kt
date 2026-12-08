package com.hpl.voiceoperating.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hpl.voiceoperating.R
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(vm: MainViewModel) {
    LaunchedEffect(Unit) {
        delay(900)
        vm.replace(if (vm.settings.onboarded) Screen.HOME else Screen.WELCOME)
    }
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Image(painterResource(R.drawable.ic_logo), contentDescription = null, modifier = Modifier.size(140.dp))
        Text("HPL VOICE OPERATING", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Your Voice. Your Phone. Your Control.", color = Muted)
    }
}

@Composable
fun WelcomeScreen(vm: MainViewModel) {
    Page(vm, "स्वागत है") {
        Panel {
            Heading("HPL VOICE OPERATING")
            Text("'हिमांशु' बोलिए और फिर लगातार commands दीजिए: WhatsApp खोलो, आवाज़ कम करो, torch चालू करो, battery बताओ।")
            Note("Hindi, English और Hinglish समझता है। Wake word पूरी तरह फोन के अंदर पहचाना जाता है।")
        }
        Panel {
            Heading("आपका control")
            Text("हर permission आप खुद देते हैं। सुनते समय notification हमेशा दिखती है। Lock screen को bypass नहीं किया जाता।")
        }
        Button(onClick = { vm.go(Screen.PERMISSIONS) }, modifier = Modifier.fillMaxWidth()) { Text("शुरू करें") }
    }
}

@Composable
fun PermissionScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val p = vm.graph.permissions
    var answered by remember { mutableIntStateOf(0) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { answered++ }

    Page(vm, "Permissions") {
        // Reading these makes the rows refresh after returning from system settings.
        val refresh = vm.resumeTick.intValue + answered
        Note("जिस feature की जरूरत हो, सिर्फ उसकी permission दें।")

        @Composable
        fun row(title: String, why: String, granted: Boolean, grant: () -> Unit) {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(title, fontWeight = FontWeight.SemiBold)
                        Note(why)
                    }
                    if (granted) Text("✓ चालू", color = Good) else OutlinedButton(onClick = grant) { Text("दें") }
                }
            }
        }

        @Composable
        fun runtime(title: String, why: String, permission: String) {
            row(title, why, refresh >= 0 && p.has(permission)) { request.launch(permission) }
        }

        runtime("Microphone (जरूरी)", "आपकी आवाज़ सुनने के लिए", Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) {
            runtime("Notifications", "सुनने की स्थिति और Stop button दिखाने के लिए", Manifest.permission.POST_NOTIFICATIONS)
        }
        row("Display over other apps (जरूरी)", "Background से WhatsApp, YouTube आदि खोलने के लिए", p.overlay()) {
            openIntent(context, p.overlayIntent())
        }
        row("Accessibility", "Back, Home, Scroll, button दबाना और text लिखना", p.accessibility()) {
            openIntent(context, p.accessibilityIntent())
        }
        row("Modify system settings", "Brightness बदलने के लिए", p.writeSettings()) { openIntent(context, p.writeSettingsIntent()) }
        row("Do Not Disturb access", "DND चालू/बंद करने के लिए", p.dnd()) { openIntent(context, p.dndIntent()) }
        runtime("Contacts", "नाम से call और message के लिए", Manifest.permission.READ_CONTACTS)
        runtime("Phone calls", "Confirm करने के बाद सीधे call लगाने के लिए", Manifest.permission.CALL_PHONE)
        runtime("Camera", "Photo और video के लिए", Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT < 29) {
            runtime("Storage", "Photo/video save करने के लिए", Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        OutlinedButton(onClick = { openIntent(context, p.appDetailsIntent()) }, modifier = Modifier.fillMaxWidth()) {
            Text("App की system settings")
        }
        Note("अगर Accessibility का switch धूसर (restricted) दिखे: App की system settings → ऊपर ⋮ → 'Allow restricted settings'.")
        Button(
            onClick = { vm.settings.onboarded = true; vm.replace(Screen.HOME) },
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) { Text("आगे बढ़ें") }
    }
}
