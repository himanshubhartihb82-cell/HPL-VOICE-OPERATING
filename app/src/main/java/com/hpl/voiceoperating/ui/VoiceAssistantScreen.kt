package com.hpl.voiceoperating.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun VoiceAssistantScreen(vm: MainViewModel) {
    val state by vm.session.state.collectAsState()
    val command by vm.session.lastCommand.collectAsState()
    val response by vm.session.lastResponse.collectAsState()
    val start = rememberAssistantStarter(vm)
    var typed by remember { mutableStateOf("") }

    Page(vm, "Voice Assistant") {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { VoiceOrb(state) { start(true) } }
        Text(state.name, color = Good)
        Panel {
            Note("आपने कहा")
            Text(command.ifBlank { "—" })
            Note("जवाब")
            Text(response.ifBlank { "—" })
        }
        OutlinedButton(onClick = { vm.session.stopSession() }, modifier = Modifier.fillMaxWidth()) { Text("सुनना रोकें") }
        OutlinedTextField(typed, { typed = it }, label = { Text("या command लिखें") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { if (typed.isNotBlank()) { vm.run(typed); typed = "" } }, modifier = Modifier.fillMaxWidth()) {
            Text("चलाएँ")
        }
    }
}
