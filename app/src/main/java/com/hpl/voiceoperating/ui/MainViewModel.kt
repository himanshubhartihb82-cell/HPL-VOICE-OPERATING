package com.hpl.voiceoperating.ui

import android.app.Application
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hpl.voiceoperating.HplApp
import com.hpl.voiceoperating.ai.CommandParser
import com.hpl.voiceoperating.database.CommandEntity
import com.hpl.voiceoperating.database.ModeEntity
import com.hpl.voiceoperating.models.TaskAction
import com.hpl.voiceoperating.utils.TextUtils
import kotlinx.coroutines.launch

enum class Screen {
    SPLASH, WELCOME, PERMISSIONS, HOME, ASSISTANT, COMMANDS, BUILDER, APPS, CHAT, TASKS,
    MODES, ENROLLMENT, SECURITY, SETTINGS, PRIVACY, ABOUT
}

data class ChatMessage(val fromUser: Boolean, val text: String)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val graph = (app as HplApp).graph
    val settings = graph.settings
    val session = graph.session

    private val stack = mutableStateListOf(Screen.SPLASH)
    val screen: Screen get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    val resumeTick = mutableIntStateOf(0)
    var autoStarted = false

    /** Command currently open in the builder. */
    val draft = mutableStateOf<CommandEntity?>(null)

    val commands = graph.db.commands().observe()
    val modes = graph.db.modes().observe()
    val history = graph.db.history().observe()

    val chat = mutableStateListOf<ChatMessage>()
    val chatBusy = mutableStateOf(false)

    fun go(target: Screen) {
        if (screen != target) stack.add(target)
    }

    fun replace(target: Screen) {
        stack.clear()
        stack.add(target)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun save(command: CommandEntity) = viewModelScope.launch { graph.db.commands().save(command) }
    fun delete(command: CommandEntity) = viewModelScope.launch { graph.db.commands().delete(command) }
    fun save(mode: ModeEntity) = viewModelScope.launch { graph.db.modes().save(mode) }
    fun delete(mode: ModeEntity) = viewModelScope.launch { graph.db.modes().delete(mode) }
    fun clearHistory() = viewModelScope.launch { graph.db.history().clear() }
    fun run(text: String) = viewModelScope.launch { session.submitText(text) }

    fun send(text: String) {
        if (text.isBlank() || chatBusy.value) return
        chat.add(ChatMessage(true, text.trim()))
        chatBusy.value = true
        viewModelScope.launch {
            try {
                chat.add(ChatMessage(false, reply(text.trim())))
            } finally {
                chatBusy.value = false
            }
        }
    }

    /** Phone commands are handled on the device; everything else goes to the AI if allowed. */
    private suspend fun reply(text: String): String {
        val custom = graph.db.commands().enabled().any { TextUtils.normalize(it.trigger) == TextUtils.normalize(text) }
        val local = CommandParser.parseAll(text, graph.db.modes().all().map { it.name })
        if (custom || local.none { it is TaskAction.Unknown }) return session.submitText(text)
        if (!graph.ai.usable()) {
            return "इस सवाल के जवाब के लिए Settings में AI चालू करें, consent दें और अपनी API key डालें।"
        }
        val history = chat.takeLast(10).map { (if (it.fromUser) "user" else "assistant") to it.text }
        return graph.ai.chat(history, "You are HPL, a helpful assistant. Reply briefly in the user's language (Hindi, English or Hinglish).")
            .getOrElse { "AI से जवाब नहीं मिला: ${it.message}" }
    }
}
