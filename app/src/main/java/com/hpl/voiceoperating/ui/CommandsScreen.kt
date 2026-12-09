package com.hpl.voiceoperating.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.hpl.voiceoperating.data.VoiceCommand
import kotlinx.coroutines.launch

@Composable
fun CommandsScreen(vm: MainViewModel) {
    var editing by remember { mutableStateOf<VoiceCommand?>(null) }
    val current = editing

    Heading(vm.t("commands"))
    if (current != null) {
        CommandEditor(vm, current) { editing = null }
        return
    }
    Button(
        onClick = { editing = VoiceCommand(System.currentTimeMillis(), "") },
        modifier = Modifier.fillMaxWidth()
    ) { Text("+ " + vm.t("add")) }

    vm.settings.commands.forEach { c ->
        Panel(onClick = { editing = c }) {
            Text("“${c.phrase}”")
            Note("→ " + c.packageName.ifBlank { c.command })
        }
    }
}

@Composable
private fun CommandEditor(vm: MainViewModel, initial: VoiceCommand, onDone: () -> Unit) {
    var command by remember(initial.id) { mutableStateOf(initial) }
    var picking by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val apps = remember { vm.graph.apps.list() }

    OutlinedTextField(
        command.phrase, { command = command.copy(phrase = it) },
        label = { Text(vm.t("phrase")) }, modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        command.command, { command = command.copy(command = it, packageName = "") },
        label = { Text(vm.t("action")) }, modifier = Modifier.fillMaxWidth()
    )
    OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
        Text(apps.firstOrNull { it.packageName == command.packageName }?.label ?: vm.t("choose_app"))
    }
    Panel {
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
                        command = command.copy(heard = (command.heard + heard).distinct().takeLast(5))
                        status = vm.t("learned", heard)
                    }
                    busy = false
                }
            }
        ) { Text("🎤 " + vm.t("teach")) }
        if (status.isNotEmpty()) Text(status)
        command.heard.forEach { Note("• $it") }
    }
    Button(
        enabled = command.phrase.isNotBlank() && (command.command.isNotBlank() || command.packageName.isNotBlank()),
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            vm.settings.commands = vm.settings.commands.filter { it.id != command.id } +
                command.copy(phrase = command.phrase.trim(), command = command.command.trim())
            vm.session.refresh()
            onDone()
        }
    ) { Text(vm.t("save")) }
    Row {
        TextButton(onClick = onDone) { Text(vm.t("cancel")) }
        TextButton(onClick = {
            vm.settings.commands = vm.settings.commands.filter { it.id != command.id }
            vm.session.refresh()
            onDone()
        }) { Text(vm.t("delete")) }
    }

    if (picking) {
        ChoiceDialog(vm.t("choose_app"), apps.map { it.packageName to it.label }, { picking = false }) { chosen ->
            command = command.copy(packageName = chosen, command = "")
            picking = false
        }
    }
}
