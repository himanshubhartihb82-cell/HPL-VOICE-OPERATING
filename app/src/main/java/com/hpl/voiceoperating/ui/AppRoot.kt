package com.hpl.voiceoperating.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun AppRoot(vm: MainViewModel) {
    val colors = MaterialTheme.colorScheme
    val background = Brush.verticalGradient(
        listOf(colors.primary.copy(alpha = 0.22f), colors.background, colors.secondary.copy(alpha = 0.14f))
    )
    BackHandler(enabled = vm.showSetup.value && vm.settings.onboarded) { vm.showSetup.value = false }
    BackHandler(enabled = !vm.showSetup.value && vm.tab.value != Tab.HOME) { vm.tab.value = Tab.HOME }

    Box(Modifier.fillMaxSize().background(colors.background).background(background)) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = colors.onBackground,
            bottomBar = {
                if (!vm.showSetup.value) {
                    NavigationBar {
                        listOf(
                            Triple(Tab.HOME, Icons.Filled.Home, "home"),
                            Triple(Tab.COMMANDS, Icons.Filled.Bolt, "commands"),
                            Triple(Tab.SETTINGS, Icons.Filled.Settings, "settings")
                        ).forEach { (tab, icon, label) ->
                            NavigationBarItem(
                                selected = vm.tab.value == tab,
                                onClick = { vm.tab.value = tab },
                                icon = { Icon(icon, contentDescription = null) },
                                label = { Text(vm.t(label), maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (vm.showSetup.value) SetupScreen(vm)
                else when (vm.tab.value) {
                    Tab.HOME -> HomeScreen(vm)
                    Tab.COMMANDS -> CommandsScreen(vm)
                    Tab.SETTINGS -> SettingsScreen(vm)
                }
            }
        }
    }

    val confirmation by vm.session.confirmation.collectAsState()
    confirmation?.let { c ->
        AlertDialog(
            onDismissRequest = { vm.session.answerConfirmation(false) },
            title = { Text(c.question) },
            text = { Text(c.preview) },
            confirmButton = { TextButton(onClick = { vm.session.answerConfirmation(true) }) { Text(vm.t("yes")) } },
            dismissButton = { TextButton(onClick = { vm.session.answerConfirmation(false) }) { Text(vm.t("no")) } }
        )
    }
}
