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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.hpl.voiceoperating.database.ModeEntity
import kotlin.math.roundToInt

@Composable
fun CustomModeScreen(vm: MainViewModel) {
    val modes by vm.modes.collectAsState(initial = emptyList())
    var editing by remember { mutableStateOf<ModeEntity?>(null) }

    Page(vm, "Custom Modes") {
        val current = editing
        if (current == null) {
            Button(onClick = { editing = ModeEntity(name = "") }, modifier = Modifier.fillMaxWidth()) { Text("+ नया Mode") }
            Note("बोलिए: \"<नाम> mode चालू करो\"")
            modes.forEach { m ->
                Panel {
                    Heading("${m.name} mode")
                    Row {
                        TextButton(onClick = { vm.run("${m.name} mode चालू करो") }) { Text("चालू करें") }
                        TextButton(onClick = { editing = m }) { Text("Edit") }
                        TextButton(onClick = { vm.delete(m) }) { Text("Delete", color = Bad) }
                    }
                }
            }
        } else {
            ModeEditor(vm, current, onDone = { editing = null })
        }
    }
}

@Composable
private fun ModeEditor(vm: MainViewModel, initial: ModeEntity, onDone: () -> Unit) {
    var mode by remember(initial.id) { mutableStateOf(initial) }
    var picking by remember { mutableStateOf(0) }

    OutlinedTextField(mode.name, { mode = mode.copy(name = it) }, label = { Text("Mode का नाम") }, modifier = Modifier.fillMaxWidth())
    OutlinedButton(onClick = { picking = 1 }, modifier = Modifier.fillMaxWidth()) {
        Text("पहला App: " + mode.appPackage.ifBlank { "कोई नहीं" })
    }
    OutlinedButton(onClick = { picking = 2 }, modifier = Modifier.fillMaxWidth()) {
        Text("दूसरा App: " + mode.secondAppPackage.ifBlank { "कोई नहीं" })
    }
    Panel {
        Level("Brightness", mode.brightness) { mode = mode.copy(brightness = it) }
        Level("Media volume", mode.volume) { mode = mode.copy(volume = it) }
        SwitchRow("Do Not Disturb बदलें", mode.dnd >= 0) { mode = mode.copy(dnd = if (it) 1 else -1) }
        if (mode.dnd >= 0) SwitchRow("DND चालू रखें", mode.dnd == 1) { mode = mode.copy(dnd = if (it) 1 else 0) }
        SwitchRow("Display/Dark theme settings खोलें", mode.openDisplaySettings) { mode = mode.copy(openDisplaySettings = it) }
        SwitchRow("इसके बाद सुनना बंद करें", mode.stopListening) { mode = mode.copy(stopListening = it) }
    }
    Button(
        enabled = mode.name.isNotBlank(),
        onClick = { vm.save(mode.copy(name = mode.name.trim().lowercase())); onDone() },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Save") }
    TextButton(onClick = onDone) { Text("रद्द करें") }

    if (picking != 0) {
        AppPicker(vm, { picking = 0 }) { app ->
            val value = app?.packageName ?: ""
            mode = if (picking == 1) mode.copy(appPackage = value) else mode.copy(secondAppPackage = value)
            picking = 0
        }
    }
}

@Composable
private fun Level(title: String, value: Int, onChange: (Int) -> Unit) {
    SwitchRow("$title बदलें", value >= 0) { onChange(if (it) 50 else -1) }
    if (value >= 0) {
        Note("$value%")
        Slider(value = value.toFloat(), onValueChange = { onChange(it.roundToInt()) }, valueRange = 0f..100f)
    }
}
