package com.hpl.voiceoperating.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hpl.voiceoperating.i18n.Strings

@Composable
fun SetupScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val p = vm.graph.permissions
    var answered by remember { mutableIntStateOf(0) }
    var choosing by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { answered++ }
    // Reading these redraws the rows after returning from system settings.
    val tick = vm.resumeTick.intValue + answered

    Heading(vm.t("setup"))
    OutlinedButton(onClick = { choosing = true }) {
        Text("🌐 " + (Strings.languages.firstOrNull { it.first == vm.settings.appLanguage }?.second ?: ""))
    }

    @Composable
    fun row(key: String, granted: Boolean, grant: () -> Unit) {
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(vm.t(key), Modifier.weight(1f).padding(end = 8.dp))
                if (granted) Text("✓ " + vm.t("granted"), color = MaterialTheme.colorScheme.primary)
                else Button(onClick = grant) { Text(vm.t("allow")) }
            }
        }
    }

    @Composable
    fun runtime(key: String, permission: String) {
        row(key, tick >= 0 && p.has(permission)) { request.launch(permission) }
    }

    runtime("p_mic", Manifest.permission.RECORD_AUDIO)
    if (Build.VERSION.SDK_INT >= 33) runtime("p_notif", Manifest.permission.POST_NOTIFICATIONS)
    row("p_overlay", p.overlay()) { openIntent(context, p.overlayIntent()) }
    row("p_access", p.accessibility()) { openIntent(context, p.accessibilityIntent()) }
    row("p_battery", p.battery()) { openIntent(context, p.batteryIntent()) }
    row("p_settings", p.writeSettings()) { openIntent(context, p.writeSettingsIntent()) }
    row("p_dnd", p.dnd()) { openIntent(context, p.dndIntent()) }
    runtime("p_contacts", Manifest.permission.READ_CONTACTS)
    runtime("p_call", Manifest.permission.CALL_PHONE)
    runtime("p_camera", Manifest.permission.CAMERA)
    if (Build.VERSION.SDK_INT < 29) runtime("p_settings", Manifest.permission.WRITE_EXTERNAL_STORAGE)

    Note(vm.t("restricted"))
    OutlinedButton(onClick = { openIntent(context, p.appDetailsIntent()) }, modifier = Modifier.fillMaxWidth()) {
        Text(vm.t("app_info"))
    }
    Button(
        onClick = { vm.settings.onboarded = true; vm.showSetup.value = false },
        modifier = Modifier.fillMaxWidth()
    ) { Text(vm.t("continue")) }

    if (choosing) {
        ChoiceDialog(vm.t("app_language"), Strings.languages, { choosing = false }) {
            vm.settings.appLanguage = it
            choosing = false
        }
    }
}
