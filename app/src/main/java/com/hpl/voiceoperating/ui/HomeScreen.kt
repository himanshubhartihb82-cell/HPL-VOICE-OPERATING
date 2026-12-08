package com.hpl.voiceoperating.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hpl.voiceoperating.R
import com.hpl.voiceoperating.models.AssistantState
import com.hpl.voiceoperating.services.VoiceForegroundService
import com.hpl.voiceoperating.voice.VoskModels

@Composable
fun HomeScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val state by vm.session.state.collectAsState()
    val command by vm.session.lastCommand.collectAsState()
    val response by vm.session.lastResponse.collectAsState()
    val start = rememberAssistantStarter(vm)

    // Begin wake word standby once per app launch.
    LaunchedEffect(Unit) {
        if (!vm.autoStarted && vm.settings.assistantEnabled && vm.settings.wakeEnabled && vm.graph.permissions.mic()) {
            vm.autoStarted = true
            start(false)
        }
    }

    Page(vm, "HPL VOICE OPERATING") {
        val tick = vm.resumeTick.intValue
        val mic = tick >= 0 && vm.graph.permissions.mic()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_logo), contentDescription = null, modifier = Modifier.size(48.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(state.name, color = if (state == AssistantState.OFFLINE) Muted else Good, fontWeight = FontWeight.Bold)
                Note("Microphone: " + if (mic) "Allowed" else "Permission नहीं")
                Note(
                    "Wake word: " + when {
                        !VoskModels.hasSpeech(context) -> "Model APK में नहीं है"
                        !vm.settings.wakeEnabled -> "बंद"
                        state == AssistantState.STANDBY -> "'हिमांशु' सुन रहा है"
                        state == AssistantState.OFFLINE -> "Service बंद"
                        else -> "Session चालू"
                    }
                )
            }
            Icon(Icons.Filled.Settings, contentDescription = "Settings", modifier = Modifier.size(32.dp).clickable { vm.go(Screen.SETTINGS) })
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { VoiceOrb(state) { start(true) } }
        Button(onClick = { start(true) }, modifier = Modifier.fillMaxWidth()) { Text("Assistant Activate करें") }
        if (state != AssistantState.OFFLINE) {
            OutlinedButton(onClick = { VoiceForegroundService.stop(context) }, modifier = Modifier.fillMaxWidth()) {
                Text("Assistant पूरी तरह बंद करें")
            }
        } else if (vm.settings.wakeEnabled) {
            OutlinedButton(onClick = { start(false) }, modifier = Modifier.fillMaxWidth()) { Text("'हिमांशु' Standby शुरू करें") }
        }
        Panel(onClick = { vm.go(Screen.ASSISTANT) }) {
            Note("आख़िरी command")
            Text(command.ifBlank { "—" })
            Note("Assistant का जवाब")
            Text(response.ifBlank { "—" })
        }
        Heading("Quick shortcuts")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (name in listOf("WhatsApp", "YouTube", "Camera")) {
                OutlinedButton(onClick = { vm.graph.launcherManager.open(name) }, modifier = Modifier.weight(1f)) { Text(name, maxLines = 1) }
            }
        }
        Heading("Features")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tile(vm, "Voice Commands", Icons.Filled.RecordVoiceOver, Screen.COMMANDS, Modifier.weight(1f))
            Tile(vm, "AI Chat", Icons.Filled.Chat, Screen.CHAT, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tile(vm, "Apps", Icons.Filled.Apps, Screen.APPS, Modifier.weight(1f))
            Tile(vm, "Modes", Icons.Filled.Tune, Screen.MODES, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tile(vm, "Tasks", Icons.Filled.Checklist, Screen.TASKS, Modifier.weight(1f))
            Tile(vm, "Voice Security", Icons.Filled.Security, Screen.SECURITY, Modifier.weight(1f))
        }
        Row(Modifier.padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tile(vm, "Permissions", Icons.Filled.Settings, Screen.PERMISSIONS, Modifier.weight(1f))
            Tile(vm, "About", Icons.Filled.Info, Screen.ABOUT, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Tile(vm: MainViewModel, title: String, icon: ImageVector, target: Screen, modifier: Modifier) {
    Box(modifier) {
        Panel(onClick = { vm.go(target) }) {
            Icon(icon, contentDescription = null, tint = Purple)
            Text(title, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Start, maxLines = 1)
        }
    }
}
