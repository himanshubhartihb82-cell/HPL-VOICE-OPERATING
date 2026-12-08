package com.hpl.voiceoperating.voice

import android.content.Context
import android.content.Intent
import com.hpl.voiceoperating.ai.ActionExecutor
import com.hpl.voiceoperating.ai.CommandParser
import com.hpl.voiceoperating.ai.IntentProcessor
import com.hpl.voiceoperating.ai.Interaction
import com.hpl.voiceoperating.ai.TaskPlanner
import com.hpl.voiceoperating.database.AppDatabase
import com.hpl.voiceoperating.database.HistoryEntity
import com.hpl.voiceoperating.database.SettingsStore
import com.hpl.voiceoperating.models.AssistantState
import com.hpl.voiceoperating.models.TaskAction
import com.hpl.voiceoperating.security.AuthenticationManager
import com.hpl.voiceoperating.security.PermissionManager
import com.hpl.voiceoperating.services.VoiceForegroundService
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

data class Confirmation(val title: String, val preview: String, val answer: CompletableDeferred<Boolean>)

/** Owns the microphone and the conversation: standby (wake word) -> listening -> acting -> standby. */
class VoiceSessionManager(
    private val context: Context,
    private val settings: SettingsStore,
    private val permissions: PermissionManager,
    private val db: AppDatabase,
    private val processor: IntentProcessor,
    private val planner: TaskPlanner,
    private val executor: ActionExecutor,
    private val auth: AuthenticationManager,
    private val speaker: SpeakerVerificationManager,
    private val enrollment: VoiceEnrollmentManager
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
    private val _lastResponse = MutableStateFlow("")
    val lastResponse: StateFlow<String> = _lastResponse
    private val _confirmation = MutableStateFlow<Confirmation?>(null)
    val confirmation: StateFlow<Confirmation?> = _confirmation

    fun onServiceStarted(activateNow: Boolean) {
        serviceRunning = true
        if (activateNow) activate()
        else if (sessionJob?.isActive != true) scope.launch { standby() }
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

    /** Re-reads wake word settings. */
    fun refresh() {
        if (serviceRunning && sessionJob?.isActive != true && !micBorrowed) scope.launch { standby() }
    }

    fun activate() {
        if (!settings.assistantEnabled || sessionJob?.isActive == true || micBorrowed) return
        sessionJob = scope.launch { runSession() }
    }

    fun stopSession() {
        tts.stop()
        sessionJob?.cancel()
    }

    /** Frees the microphone for voice enrollment, then restores standby. */
    suspend fun <T> withMicrophone(block: suspend () -> T): T {
        micBorrowed = true
        try {
            sessionJob?.cancelAndJoin()
            wake.stop()
            return block()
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
        if (settings.wakeEnabled && permissions.mic()) {
            wake.start(
                settings.activeWakeWords(),
                onDetected = { scope.launch { activate() } },
                onError = { message -> _lastResponse.value = message }
            )
        }
    }

    private suspend fun runSession() {
        val voice = Conversation(true)
        try {
            wake.stop()
            speak(executor.say("जी बताइए, मैं आपकी क्या मदद कर सकता हूँ?", "Yes, how can I help you?"))
            var lastHeard = System.currentTimeMillis()
            var errors = 0
            while (true) {
                _state.value = AssistantState.LISTENING
                when (val result = stt.listen(settings.language, settings.preferOffline)) {
                    is SpeechResult.Text -> {
                        errors = 0
                        val end = handle(result.text, voice, true)
                        if (end || !settings.continuous) break
                        lastHeard = System.currentTimeMillis()
                    }
                    is SpeechResult.Silence -> {
                        if (System.currentTimeMillis() - lastHeard > settings.timeoutSeconds * 1000L) break
                        delay(200)
                    }
                    is SpeechResult.Error -> {
                        _lastResponse.value = result.message
                        if (result.fatal || ++errors >= 3) {
                            speak(result.message)
                            break
                        }
                        delay(800)
                    }
                }
            }
        } finally {
            withContext(NonCancellable) {
                _confirmation.value = null
                if (!micBorrowed) {
                    standby()
                    // Nothing left to listen for: remove the notification and release the mic service.
                    if (serviceRunning && !settings.wakeEnabled) {
                        context.stopService(Intent(context, VoiceForegroundService::class.java))
                    }
                }
            }
        }
    }

    /** Typed commands from the chat screen. Returns the reply text. */
    suspend fun submitText(text: String): String = handleText(text)

    private suspend fun handleText(text: String): String {
        val chat = Conversation(false)
        handle(text, chat, false)
        return chat.replies.joinToString("\n").ifBlank { _lastResponse.value }
    }

    /** Returns true when the conversation should end. */
    private suspend fun handle(text: String, io: Conversation, voice: Boolean): Boolean = commandLock.withLock {
        _lastCommand.value = text
        _state.value = AssistantState.PROCESSING
        executor.endSessionRequested = false
        val plan = processor.process(text)

        if (plan.actions.singleOrNull() is TaskAction.Stop) {
            io.report(executor.say("Assistant बंद किया जा रहा है।", "Stopping the assistant."))
            if (!voice) restoreState()
            return@withLock true
        }
        if (plan.requiresOwner && !verifyOwner(io, voice)) {
            val message = executor.say(
                "Voice Verification सफल नहीं हुई। कृपया दोबारा कोशिश करें।",
                "Verification failed. Please try again."
            )
            io.report(message)
            log(text, message, false)
            if (!voice) restoreState()
            return@withLock false
        }
        val results = planner.run(plan.actions, io)
        log(text, results.joinToString(" ") { it.message }, results.all { it.ok })
        if (!voice) restoreState()
        executor.endSessionRequested
    }

    private fun restoreState() {
        _state.value = if (serviceRunning) AssistantState.STANDBY else AssistantState.OFFLINE
    }

    private suspend fun log(command: String, result: String, ok: Boolean) {
        db.history().add(HistoryEntity(time = System.currentTimeMillis(), command = command, result = result.take(300), success = ok))
    }

    private suspend fun verifyOwner(io: Conversation, voice: Boolean): Boolean {
        if (!settings.privateCommands) return false
        if (voice && enrollment.profile() != null && speaker.available()) {
            speak(executor.say("पहचान के लिए बोलिए: मेरा फोन मेरी आवाज़ से नियंत्रित होगा।",
                "To verify, say: my phone is controlled by my voice."))
            _state.value = AssistantState.LISTENING
            val sample = speaker.capture(5)
            _state.value = AssistantState.PROCESSING
            if (sample != null && enrollment.score(sample) >= settings.voiceThreshold) return true
            speak(executor.say("आवाज़ match नहीं हुई।", "Your voice did not match."))
        }
        return settings.deviceAuthFallback && io.deviceAuth("Private command")
    }

    private suspend fun speak(text: String) {
        _lastResponse.value = text
        if (!settings.voiceResponse) return
        _state.value = AssistantState.SPEAKING
        tts.speak(text, settings.language)
    }

    fun answerConfirmation(yes: Boolean) {
        _confirmation.value?.answer?.complete(yes)
    }

    private inner class Conversation(val voice: Boolean) : Interaction {
        val replies = mutableListOf<String>()

        override suspend fun report(message: String) {
            replies.add(message)
            if (voice) speak(message) else _lastResponse.value = message
        }

        override suspend fun deviceAuth(title: String): Boolean = auth.authenticate(title)

        override suspend fun ask(question: String): String? {
            if (!voice) {
                replies.add(question)
                return null
            }
            speak(question)
            _state.value = AssistantState.LISTENING
            return (stt.listen(settings.language, settings.preferOffline) as? SpeechResult.Text)?.text
        }

        /** Answered by voice ("हां"/"नहीं") or with the on-screen buttons. No answer means no. */
        override suspend fun confirm(title: String, preview: String): Boolean {
            val answer = CompletableDeferred<Boolean>()
            _confirmation.value = Confirmation(title, preview, answer)
            var listener: Job? = null
            try {
                if (voice) {
                    speak("$title $preview। " + executor.say("हां या नहीं बोलिए।", "Say yes or no."))
                    listener = scope.launch {
                        var tries = 0
                        while (!answer.isCompleted && tries++ < 3) {
                            _state.value = AssistantState.LISTENING
                            val heard = (stt.listen(settings.language, settings.preferOffline) as? SpeechResult.Text)?.text ?: continue
                            if (CommandParser.isNo(heard)) answer.complete(false)
                            else if (CommandParser.isYes(heard)) answer.complete(true)
                        }
                        answer.complete(false)
                    }
                }
                return withTimeoutOrNull(60_000) { answer.await() } ?: false
            } finally {
                listener?.cancel()
                _confirmation.value = null
                _state.value = AssistantState.PROCESSING
            }
        }
    }
}
