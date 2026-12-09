package com.hpl.voiceoperating.ui

import android.app.Application
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hpl.voiceoperating.HplApp
import com.hpl.voiceoperating.i18n.Strings
import kotlinx.coroutines.launch

enum class Tab { HOME, COMMANDS, SETTINGS }

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val graph = (app as HplApp).graph
    val settings = graph.settings
    val session = graph.session

    val tab = mutableStateOf(Tab.HOME)
    val showSetup = mutableStateOf(!graph.settings.onboarded)
    val resumeTick = mutableIntStateOf(0)
    var autoStarted = false

    /** Translated screen text. */
    fun t(key: String, arg: String = "") = Strings.get(settings.appLanguage, key, arg)

    fun run(text: String) = viewModelScope.launch { session.submitText(text) }

    fun chooseSpeechLanguage(tag: String, onFailed: () -> Unit) {
        settings.speechLanguage = tag
        viewModelScope.launch { if (!graph.translator.prepare(tag)) onFailed() }
    }
}
