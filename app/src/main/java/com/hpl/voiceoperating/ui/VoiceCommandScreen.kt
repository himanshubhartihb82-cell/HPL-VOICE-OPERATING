package com.hpl.voiceoperating.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.hpl.voiceoperating.database.CommandEntity
import com.hpl.voiceoperating.models.ActionType

@Composable
fun VoiceCommandScreen(vm: MainViewModel) {
    val commands by vm.commands.collectAsState(initial = emptyList())
    Page(vm, "Voice Commands") {
        Button(onClick = { vm.draft.value = null; vm.go(Screen.BUILDER) }, modifier = Modifier.fillMaxWidth()) {
            Text("+ नया Command")
        }
        if (commands.isEmpty()) Note("अभी कोई custom command नहीं है।")
        commands.forEach { c ->
            Panel {
                SwitchRow(c.name, c.enabled, "\"${c.trigger}\"" + if (c.requireOwner) "  🔒" else "") {
                    vm.save(c.copy(enabled = it))
                }
                Row {
                    TextButton(onClick = { vm.draft.value = c; vm.go(Screen.BUILDER) }) { Text("Edit") }
                    TextButton(onClick = { vm.delete(c) }) { Text("Delete", color = Bad) }
                }
            }
        }
        Panel {
            Heading("पहले से मौजूद commands")
            listOf(
                "WhatsApp खोलो / open YouTube", "आवाज़ बढ़ाओ / volume maximum करो", "Brightness 50% करो",
                "Torch on kar do / flashlight बंद करो", "Battery कितनी है? / समय बताओ / आज कौन सी तारीख है?",
                "DND चालू करो", "Photo खींचो / video recording शुरू करो / recording बंद करो",
                "Gallery खोलो / videos खोलो", "Papa को call करो", "Papa को message भेजो कि मैं घर आ रहा हूँ",
                "WhatsApp पर Papa को message भेजो कि ...", "YouTube पर motivational video search करो",
                "Back जाओ / Home पर जाओ / नीचे scroll करो", "Like पर click करो / hello टाइप करो / screen पढ़ो",
                "Study mode चालू करो", "torch चालू करो और आवाज़ कम करो", "Stop / रुको"
            ).forEach { Note("• $it") }
        }
    }
}

@Composable
fun CommandBuilderScreen(vm: MainViewModel) {
    val old = vm.draft.value
    val modes by vm.modes.collectAsState(initial = emptyList())
    var name by remember { mutableStateOf(old?.name ?: "") }
    var trigger by remember { mutableStateOf(old?.trigger ?: "") }
    var type by remember { mutableStateOf(ActionType.values().firstOrNull { it.name == old?.actionType } ?: ActionType.OPEN_APP) }
    var value by remember { mutableStateOf(old?.actionValue ?: "") }
    var owner by remember { mutableStateOf(old?.requireOwner ?: false) }
    var enabled by remember { mutableStateOf(old?.enabled ?: true) }
    var picking by remember { mutableStateOf(false) }

    Page(vm, if (old == null || old.id == 0L) "नया Command" else "Command Edit करें") {
        OutlinedTextField(name, { name = it }, label = { Text("Command का नाम") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(trigger, { trigger = it }, label = { Text("बोलने वाला वाक्य") }, modifier = Modifier.fillMaxWidth())
        Panel {
            Heading("Action")
            ActionType.values().forEach { t ->
                SwitchRow(t.label, type == t) { if (type != t) { type = t; value = "" } }
            }
        }
        when (type) {
            ActionType.OPEN_APP -> {
                Button(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (value.isBlank()) "App चुनें" else value)
                }
            }
            ActionType.TEXT_COMMAND -> OutlinedTextField(
                value, { value = it }, label = { Text("जैसे: torch चालू करो और आवाज़ कम करो") }, modifier = Modifier.fillMaxWidth()
            )
            ActionType.RUN_MODE -> modes.forEach { m -> SwitchRow(m.name, value == m.name) { value = m.name } }
            ActionType.OPEN_GALLERY -> Unit
        }
        Panel {
            SwitchRow("Owner verification जरूरी", owner) { owner = it }
            SwitchRow("Command चालू", enabled) { enabled = it }
        }
        val complete = name.isNotBlank() && trigger.isNotBlank() && (type == ActionType.OPEN_GALLERY || value.isNotBlank())
        Button(
            enabled = complete,
            onClick = {
                vm.save(CommandEntity(old?.id ?: 0, name.trim(), trigger.trim(), type.name, value.trim(), owner, enabled))
                vm.back()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save") }
        Note("'हिमांशु' wake word अलग रहता है, उसे command में लिखने की जरूरत नहीं।")
    }
    if (picking) AppPicker(vm, { picking = false }) { app -> value = app?.packageName ?: ""; picking = false }
}
