package com.hpl.voiceoperating.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

@Composable
fun AppRoot(vm: MainViewModel) {
    BackHandler(enabled = vm.canGoBack) { vm.back() }
    Surface(color = Black) {
        when (vm.screen) {
            Screen.SPLASH -> SplashScreen(vm)
            Screen.WELCOME -> WelcomeScreen(vm)
            Screen.PERMISSIONS -> PermissionScreen(vm)
            Screen.HOME -> HomeScreen(vm)
            Screen.ASSISTANT -> VoiceAssistantScreen(vm)
            Screen.COMMANDS -> VoiceCommandScreen(vm)
            Screen.BUILDER -> CommandBuilderScreen(vm)
            Screen.APPS -> AppLauncherScreen(vm)
            Screen.CHAT -> AIChatScreen(vm)
            Screen.TASKS -> TaskScreen(vm)
            Screen.MODES -> CustomModeScreen(vm)
            Screen.ENROLLMENT -> VoiceEnrollmentScreen(vm)
            Screen.SECURITY -> SecurityScreen(vm)
            Screen.SETTINGS -> SettingsScreen(vm)
            Screen.PRIVACY -> PrivacyScreen(vm)
            Screen.ABOUT -> AboutScreen(vm)
        }
    }

    val confirmation by vm.session.confirmation.collectAsState()
    confirmation?.let { c ->
        AlertDialog(
            onDismissRequest = { vm.session.answerConfirmation(false) },
            title = { Text(c.title) },
            text = { Text(c.preview) },
            confirmButton = { TextButton(onClick = { vm.session.answerConfirmation(true) }) { Text("हां") } },
            dismissButton = { TextButton(onClick = { vm.session.answerConfirmation(false) }) { Text("नहीं") } }
        )
    }
}
