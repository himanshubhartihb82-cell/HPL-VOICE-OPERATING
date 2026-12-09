package com.hpl.voiceoperating.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.hpl.voiceoperating.models.AssistantState
import com.hpl.voiceoperating.services.VoiceForegroundService

@Composable
fun HomeScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val state by vm.session.state.collectAsState()
    val command by vm.session.lastCommand.collectAsState()
    val reply by vm.session.lastReply.collectAsState()
    val heard by vm.session.heard.collectAsState()
    var typed by remember { mutableStateOf("") }
    var activate by remember { mutableStateOf(false) }

    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (vm.graph.permissions.mic()) VoiceForegroundService.start(context, activate)
        else vm.showSetup.value = true
    }
    fun start(now: Boolean) {
        activate = now
        if (vm.graph.permissions.mic()) {
            VoiceForegroundService.start(context, now)
        } else {
            val wanted = mutableListOf(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 33) wanted.add(Manifest.permission.POST_NOTIFICATIONS)
            request.launch(wanted.toTypedArray())
        }
    }

    // Begin standby once per app launch.
    LaunchedEffect(Unit) {
        if (!vm.autoStarted && vm.settings.wakeEnabled && vm.graph.permissions.mic()) {
            vm.autoStarted = true
            start(false)
        }
    }

    Text("HPL VOICE OPERATING", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
    VoiceOrb(state) { start(true) }
    Text(
        vm.t("st_" + state.name.lowercase(java.util.Locale.ROOT)),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center
    )
    if (state == AssistantState.OFFLINE) {
        Button(onClick = { start(false) }, modifier = Modifier.fillMaxWidth()) { Text(vm.t("start")) }
    } else {
        OutlinedButton(onClick = { VoiceForegroundService.stop(context) }, modifier = Modifier.fillMaxWidth()) { Text(vm.t("stop")) }
    }
    if (state == AssistantState.STANDBY && heard.isNotBlank()) Note(vm.t("heard") + ": " + heard)
    Panel {
        Note(vm.t("you_said"))
        Text(command.ifBlank { "—" })
        Note(vm.t("reply"))
        Text(reply.ifBlank { "—" })
    }
    OutlinedTextField(typed, { typed = it }, label = { Text(vm.t("type_here")) }, modifier = Modifier.fillMaxWidth())
    Button(
        enabled = typed.isNotBlank(),
        onClick = { vm.run(typed); typed = "" },
        modifier = Modifier.fillMaxWidth()
    ) { Text(vm.t("run")) }
}
