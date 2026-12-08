package com.hpl.voiceoperating.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hpl.voiceoperating.database.CommandEntity
import com.hpl.voiceoperating.models.ActionType

@Composable
fun AppLauncherScreen(vm: MainViewModel) {
    val apps = remember(vm.resumeTick.intValue) { vm.graph.apps.list() }
    var query by remember { mutableStateOf("") }
    Page(vm, "Installed Apps (${apps.size})", scroll = false) {
        OutlinedTextField(query, { query = it }, label = { Text("App खोजें") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(apps.filter { it.label.contains(query, true) }) { app ->
                Panel(onClick = { vm.graph.launcherManager.openPackage(app.packageName) }) {
                    Text(app.label)
                    Note(app.packageName)
                    TextButton(onClick = {
                        vm.draft.value = CommandEntity(
                            name = app.label, trigger = "", actionType = ActionType.OPEN_APP.name, actionValue = app.packageName
                        )
                        vm.go(Screen.BUILDER)
                    }) { Text("Voice command बनाएँ") }
                }
            }
        }
    }
}
