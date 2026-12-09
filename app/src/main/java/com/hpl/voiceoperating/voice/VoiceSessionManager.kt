package com.hpl.voiceoperating.voice

import android.content.Context
import com.hpl.voiceoperating.ai.ActionExecutor
import com.hpl.voiceoperating.ai.CommandParser
import com.hpl.voiceoperating.ai.Interaction
import com.hpl.voiceoperating.data.Settings
import com.hpl.voiceoperating.data.VoiceCommand
import com.hpl.voiceoperating.i18n.Strings
import com.hpl.voiceoperating.models.AssistantState
import com.hpl.voiceoperating.models.TaskAction
import com.hpl.voiceoperating.security.PermissionManager
import com.hpl.voiceoperating.utils.DeviceUtils
import com.hpl.voiceoperating.utils.TextUtils
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class Confirmation(val question: String, val preview: String, val answer: CompletableDeferred<Boolean>)

/** Owns the microphone: standby (offline triggers) -> listening -> acting -> standby. */
class VoiceSessionManager(
    private val context: Context,
    private val settings: Settings,
    private val permissions: PermissionManager,
    private val executor: ActionExecutor,
    val translator: SpeechTranslator
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val wake = WakeWordEngine(context)
    private val stt = SpeechRecognitionManager(context)
    private val tts = TextToSpeechManager(context)
    private val commandLock = Mutex()
    private var sessionJob: Job? = null
    private var serviceRunning = false
    private var micBorrowed = false

    private val _state = MutableStateFlow(AssistantState.OFFLINE)
    val state: StateFlow<AssistantState> = _state
    private val _lastCommand = MutableStateFlow("")
    val lastCommand: StateFlow<String> = _lastCommand
    private val _lastReply = MutableStateFlow("")
    val lastReply: StateFlow<String> = _lastReply
    private val _heard = MutableStateFlow("")
    val heard: StateFlow<String> = _heard
    private val _confirmation = MutableStateFlow<Confirmation?>(null)
    val confirmation: StateFlow<Confirmation?> = _confirmation

    private val busy get() = sessionJob?.isActive == true

    fun onServiceStarted(activateNow: Boolean) {
        serviceRunning = true
        if (activateNow) activate()
        else if (!busy) scope.launch { standby() }
    }

    fun onServiceStopped() {
        serviceRunning = false
        sessionJob?.cancel()
        tts.stop()
        scope.launch {
            wake.stop()
            _state.value = AssistantState.OFFLINE
        }
    }

    /** Re-reads wake words and saved commands. */
    fun refresh() {
        if (serviceRunning && !busy && !micBorrowed) scope.launch { standby() }
    }

    fun activate() {
        if (busy || micBorrowed) return
        sessionJob = scope.launch { conversation() }
    }

    fun stopSession() {
        tts.stop()
        sessionJob?.cancel()
    }

    /** Records how the offline recognizer hears the user's phrase. */
    suspend fun teach(): String {
        micBorrowed = true
        try {
            sessionJob?.cancelAndJoin()
            wake.stop()
            return wake.transcribe(3)
        } finally {
            micBorrowed = false
            refresh()
        }
    }

    private suspend fun standby() {
        wake.stop()
        if (!serviceRunning) {
            _state.value = AssistantState.OFFLINE
            return
        }
        _state.value = AssistantState.STANDBY
        if (!settings.wakeEnabled || !permissions.mic()) return

        // Saved commands come first so that they win over the wake word.
        val phrases = mutableListOf<String>()
        val targets = mutableListOf<VoiceCommand?>()
        settings.commands.forEach { command ->
            (listOf(command.phrase) + command.heard).forEach { phrases.add(it); targets.add(command) }
        }
        (WakeMatcher.builtIn + settings.wakeWords).forEach { phrases.add(it); targets.add(null) }

        wake.start(
            phrases,
            onHeard = { _heard.value = it.takeLast(80) },
            onDetected = { index -> scope.launch { triggered(targets[index]) } },
            onError = { _lastReply.value = executor.text(it) }
        )
    }

    private fun triggered(command: VoiceCommand?) {
        if (busy || micBorrowed) return
        DeviceUtils.wakeScreen(context)
        if (command == null) {
            activate()
            return
        }
        sessionJob = scope.launch {
            try {
                wake.stop()
                _lastCommand.value = command.phrase
                runActions(actionsFor(command), Talker(true))
            } finally {
                finishSession()
            }
        }
    }

    private suspend fun conversation() {
        val talker = Talker(true)
        try {
            wake.stop()
            speak(executor.text("greeting"))
            var lastHeard = System.currentTimeMillis()
            var errors = 0
            while (true) {
                _state.value = AssistantState.LISTENING
                when (val result = stt.listen(settings.speechLanguage)) {
                    is SpeechResult.Text -> {
                        errors = 0
                        val end = handle(result.alternatives, talker)
                        if (end || !settings.continuous) break
                        lastHeard = System.currentTimeMillis()
                    }
                    is SpeechResult.Silence -> {
                        if (System.currentTimeMillis() - lastHeard > 15_000) break
                        delay(200)
                    }
                    is SpeechResult.Error -> {
                        _lastReply.value = executor.text(result.key)
                        if (result.fatal || ++errors >= 3) {
                            speak(executor.text(result.key))
                            break
                        }
                        delay(800)
                    }
                }
            }
        } finally {
            finishSession()
        }
    }

    private suspend fun finishSession(): Unit = withContext(NonCancellable) {
        _confirmation.value = null
        if (!micBorrowed) standby()
    }

    /** Typed commands from the home screen. */
    suspend fun submitText(text: String) {
        handle(listOf(text), Talker(false))
        _state.value = if (serviceRunning) AssistantState.STANDBY else AssistantState.OFFLINE
    }

    private fun savedCommand(alternatives: List<String>): VoiceCommand? {
        val said = alternatives.map { TextUtils.toLatin(TextUtils.normalize(it)) }
        return settings.commands.firstOrNull { TextUtils.toLatin(TextUtils.normalize(it.phrase)) in said }
    }

    private fun actionsFor(command: VoiceCommand): List<TaskAction> =
        if (command.packageName.isNotBlank()) listOf(TaskAction.OpenPackage(command.packageName))
        else CommandParser.parseAll(command.command)

    private suspend fun understand(alternatives: List<String>, talker: Talker): List<TaskAction> {
        savedCommand(alternatives)?.let { return actionsFor(it) }
        val tag = settings.speechLanguage
        if (translator.needed(tag)) {
            val english = translator.toEnglish(alternatives.first(), tag)
            if (english == null) {
                talker.say(executor.text("pack_failed"))
                return emptyList()
            }
            // A dictated message must stay in the user's own words, so ask for it again.
            return CommandParser.parseAll(english).map {
                if (it is TaskAction.Message) it.copy(text = "") else it
            }
        }
        // The recognizer gives several guesses: use the first one that makes sense.
        for (text in alternatives) {
            val actions = CommandParser.parseAll(text)
            if (actions.none { it is TaskAction.Unknown }) return actions
        }
        return CommandParser.parseAll(alternatives.first())
    }

    /** Returns true when the conversation should end. */
    private suspend fun handle(alternatives: List<String>, talker: Talker): Boolean = commandLock.withLock {
        _lastCommand.value = alternatives.first()
        _state.value = AssistantState.PROCESSING
        val actions = understand(alternatives, talker)
        if (actions.singleOrNull() is TaskAction.Stop) {
            talker.say(executor.text("stopping"))
            true
        } else {
            runActions(actions, talker)
            false
        }
    }

    private suspend fun runActions(actions: List<TaskAction>, talker: Talker) {
        actions.forEachIndexed { index, action ->
            _state.value = AssistantState.PROCESSING
            val result = try {
                executor.execute(action, talker)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                com.hpl.voiceoperating.ai.StepResult(false, executor.text("failed"))
            }
            talker.say(result.message)
            // Give a freshly opened app time to appear before the next step.
            if (index < actions.lastIndex) delay(1200)
        }
    }

    private suspend fun speak(message: String) {
        _lastReply.value = message
        if (!settings.voiceReply) return
        _state.value = AssistantState.SPEAKING
        tts.speak(message, Strings.localeTag(settings.appLanguage))
    }

    fun answerConfirmation(yes: Boolean) {
        _confirmation.value?.answer?.complete(yes)
    }

    private inner class Talker(val voice: Boolean) : Interaction {
        override suspend fun say(message: String) {
            if (voice) speak(message) else _lastReply.value = message
        }

        override suspend fun ask(question: String): String? {
            if (!voice) {
                _lastReply.value = question
                return null
            }
            speak(question)
            _state.value = AssistantState.LISTENING
            return (stt.listen(settings.speechLanguage) as? SpeechResult.Text)?.alternatives?.first()
        }

        /** Answered by voice or with the buttons. No answer means no. */
        override suspend fun confirm(question: String, preview: String): Boolean {
            val answer = CompletableDeferred<Boolean>()
            _confirmation.value = Confirmation(question, preview, answer)
            var listener: Job? = null
            try {
                if (voice) {
                    speak("$question $preview. " + executor.text("yes_no"))
                    listener = scope.launch {
                        var tries = 0
                        while (!answer.isCompleted && tries++ < 3) {
                            _state.value = AssistantState.LISTENING
                            var said = (stt.listen(settings.speechLanguage) as? SpeechResult.Text)?.alternatives?.first()
                                ?: continue
                            if (translator.needed(settings.speechLanguage)) {
                                said = translator.toEnglish(said, settings.speechLanguage) ?: said
                            }
                            if (CommandParser.isNo(said)) answer.complete(false)
                            else if (CommandParser.isYes(said)) answer.complete(true)
                        }
                        answer.complete(false)
                    }
                }
                return withTimeoutOrNull(45_000) { answer.await() } ?: false
            } finally {
                listener?.cancel()
                _confirmation.value = null
                _state.value = AssistantState.PROCESSING
            }
        }
    }
}
