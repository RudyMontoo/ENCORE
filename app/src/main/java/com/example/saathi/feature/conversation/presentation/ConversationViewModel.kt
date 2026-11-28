package com.example.saathi.feature.conversation.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.saathi.R
import com.example.saathi.core.domain.Result
import com.example.saathi.core.domain.escalation.Escalator
import com.example.saathi.core.domain.event.ConversationEventRepository
import com.example.saathi.core.domain.model.ConversationEvent
import com.example.saathi.core.domain.model.ElderProfile
import com.example.saathi.core.domain.model.EscalationAction
import com.example.saathi.core.domain.model.SafetyAssessment
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.core.domain.onFailure
import com.example.saathi.core.domain.profile.ElderProfileRepository
import com.example.saathi.core.domain.safety.SafetyClassifier
import com.example.saathi.core.presentation.UiText
import com.example.saathi.feature.conversation.domain.ChatMessage
import com.example.saathi.feature.conversation.domain.CompanionRepository
import com.example.saathi.feature.conversation.domain.ConversationConfig
import com.example.saathi.feature.conversation.domain.SaathiPhrases
import com.example.saathi.feature.conversation.domain.Speaker
import com.example.saathi.feature.conversation.domain.SpeechError
import com.example.saathi.feature.conversation.domain.SpeechEvent
import com.example.saathi.feature.conversation.domain.SpeechSynthesizer
import com.example.saathi.feature.conversation.domain.SpeechToText
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

class ConversationViewModel(
    private val speechToText: SpeechToText,
    private val speechSynthesizer: SpeechSynthesizer,
    private val companionRepository: CompanionRepository,
    private val safetyClassifier: SafetyClassifier,
    private val escalator: Escalator,
    private val eventRepository: ConversationEventRepository,
    private val profileRepository: ElderProfileRepository,
    private val phrases: SaathiPhrases,
    private val config: ConversationConfig
) : ViewModel() {

    private val _state = MutableStateFlow(ConversationState())
    val state = _state.asStateFlow()

    private val _events = Channel<ConversationUiEvent>()
    val events = _events.receiveAsFlow()

    private var profile: ElderProfile? = null
    private val history = mutableListOf<ChatMessage>()
    private var speakJob: Job? = null
    private var listenJob: Job? = null
    private var turnJob: Job? = null
    private var silenceTimerJob: Job? = null
    private var prefetchJob: Job? = null
    private var silentRounds = 0
    private var currentTurn = 0 // Late async results only touch the UI if their turn is still current.

    init {
        viewModelScope.launch {
            profileRepository.observeProfile().collect { latest ->
                profile = latest
                _state.update { it.copy(elderName = latest.name) }
                prefetchFixedLines(latest)
            }
        }
    }

    // Greeting and safety lines are prepared up front so the emergency reply plays with no delay.
    private fun prefetchFixedLines(latest: ElderProfile) {
        val contact = latest.emergencyContacts.minByOrNull { it.priority }?.name
        val lines = listOf(
            phrases.greeting(latest.name),
            phrases.emergencyReply(latest.name, SafetyLevel.HIGH, contact),
            phrases.emergencyReply(latest.name, SafetyLevel.CRITICAL, contact),
            phrases.retryPrompt(latest.name, 1),
            phrases.retryPrompt(latest.name, 2),
            phrases.fallbackReply(latest.name)
        )
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch {
            try {
                speechSynthesizer.prefetch(lines)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Prefetch is only a speed-up; lines are still fetched when spoken.
            }
        }
    }

    fun onAction(action: ConversationAction) {
        when (action) {
            ConversationAction.OnMicClick -> onMicClick()
            is ConversationAction.OnMicPermissionResult -> onMicPermissionResult(action.granted)
            ConversationAction.OnDismissError -> _state.update { it.copy(error = null) }
            ConversationAction.OnDismissAlert -> _state.update { it.copy(alert = null) }
            ConversationAction.OnFamilyClick -> sendEvent(ConversationUiEvent.OpenDashboard)
            ConversationAction.OnPrivacyClick -> sendEvent(ConversationUiEvent.OpenPrivacy)
            ConversationAction.OnScreenStopped -> pauseConversation()
        }
    }

    private fun onMicClick() {
        when (_state.value.status) {
            VoiceStatus.IDLE -> sendEvent(ConversationUiEvent.RequestMicPermission)
            VoiceStatus.LISTENING -> {
                listenJob?.cancel()
                silenceTimerJob?.cancel()
                _state.update { it.copy(status = VoiceStatus.IDLE, partialTranscript = "") }
            }
            VoiceStatus.SPEAKING -> { // Elder interrupts Saathi to talk.
                speakJob?.cancel()
                speechSynthesizer.stop()
                resetSilence()
                startListening()
            }
            VoiceStatus.THINKING -> Unit
        }
    }

    private fun onMicPermissionResult(granted: Boolean) {
        if (!granted) {
            _state.update { it.copy(error = UiText.Resource(R.string.error_mic_permission)) }
            return
        }
        _state.update { it.copy(error = null) }
        if (!_state.value.hasStarted) {
            _state.update { it.copy(hasStarted = true) }
            val greeting = phrases.greeting(elderName())
            addToHistory(ChatMessage(Speaker.SAATHI, greeting))
            say(greeting)
        } else {
            resetSilence()
            startListening()
        }
    }

    // Speaks a line, then listens hands-free with the no-response timer running.
    private fun say(line: String) {
        listenJob?.cancel()
        speakJob?.cancel()
        speakJob = viewModelScope.launch {
            _state.update { it.copy(status = VoiceStatus.SPEAKING, saathiLine = line, partialTranscript = "") }
            speechSynthesizer.speak(line).onFailure { error -> _state.update { it.copy(error = error.toUiText()) } }
            armSilenceTimer()
            startListening()
        }
    }

    private fun startListening(delayMillis: Long = 0) {
        listenJob?.cancel()
        listenJob = viewModelScope.launch {
            if (delayMillis > 0) delay(delayMillis)
            _state.update { it.copy(status = VoiceStatus.LISTENING, partialTranscript = "") }
            speechToText.listen(config.languageTag).collect { event ->
                when (event) {
                    is SpeechEvent.Partial -> _state.update { it.copy(partialTranscript = event.text) }
                    is SpeechEvent.Final -> onElderSpoke(event.text)
                    is SpeechEvent.Failed -> onListenFailed(event.error)
                }
            }
        }
    }

    private fun onListenFailed(error: SpeechError) {
        when (error) {
            // Recognizer stops after a few silent seconds; keep listening until the no-response timer decides.
            SpeechError.NO_SPEECH, SpeechError.BUSY ->
                if (silenceTimerJob?.isActive == true) startListening(config.relistenDelayMillis)
                else _state.update { it.copy(status = VoiceStatus.IDLE, partialTranscript = "") }
            // A broken mic is not silence, so stop the timer instead of alerting family.
            else -> {
                resetSilence()
                _state.update { it.copy(status = VoiceStatus.IDLE, partialTranscript = "", error = error.toUiText()) }
            }
        }
    }

    private fun onElderSpoke(text: String) {
        resetSilence()
        currentTurn++
        addToHistory(ChatMessage(Speaker.ELDER, text))
        _state.update {
            it.copy(
                status = VoiceStatus.THINKING,
                elderLine = text,
                partialTranscript = "",
                checkInSent = false,
                error = null,
                steps = listOf(AgentStepUi(StepKind.HEARD, StepStatus.DONE), AgentStepUi(StepKind.SAFETY, StepStatus.RUNNING))
            )
        }
        turnJob?.cancel()
        turnJob = viewModelScope.launch { runTurn(text) }
    }

    private suspend fun runTurn(text: String) {
        val safety = classify(text)
        setStep(StepKind.SAFETY, StepStatus.DONE, safety.level.toUiText())
        val event = ConversationEvent(
            id = UUID.randomUUID().toString(),
            elderId = profile?.elderId.orEmpty(),
            timestampMillis = System.currentTimeMillis(),
            transcriptSnippet = text.take(config.snippetLimit),
            safety = safety
        )
        if (safety.level >= SafetyLevel.HIGH) respondToEmergency(event) else respondNormally(event)
    }

    // Fixed calm reply plus an immediate family alert; never waits on the AI.
    private fun respondToEmergency(event: ConversationEvent) {
        val turn = currentTurn
        val contact = primaryContactName()
        val alert = AlertUi(event.safety.level, event.safety.reason, contact, AlertStatus.SENDING)
        _state.update { it.copy(alert = alert) }
        setStep(StepKind.ALERT, StepStatus.RUNNING)
        viewModelScope.launch {
            val action = escalateAndSave(event)
            val sent = action == EscalationAction.FAMILY_ALERT_SENT || action == EscalationAction.EMERGENCY_GUIDANCE_GIVEN
            _state.update { s ->
                if (s.alert != alert) s else s.copy(alert = alert.copy(status = if (sent) AlertStatus.SENT else AlertStatus.NOT_SENT))
            }
            if (turn == currentTurn) setStep(StepKind.ALERT, if (sent) StepStatus.DONE else StepStatus.FAILED)
        }
        val line = phrases.emergencyReply(elderName(), event.safety.level, contact)
        setStep(StepKind.REPLY, StepStatus.DONE, UiText.Resource(R.string.source_scripted))
        addToHistory(ChatMessage(Speaker.SAATHI, line))
        say(line)
    }

    private suspend fun respondNormally(event: ConversationEvent) {
        val turn = currentTurn
        viewModelScope.launch {
            val action = escalateAndSave(event)
            val alerted = action == EscalationAction.FAMILY_ALERT_SENT || action == EscalationAction.CHECK_IN_ALERT_SENT
            if (turn == currentTurn) {
                if (alerted) setStep(StepKind.ALERT, StepStatus.DONE)
                else setStep(StepKind.ALERT, StepStatus.SKIPPED, UiText.Resource(R.string.step_not_needed))
            }
        }
        setStep(StepKind.REPLY, StepStatus.RUNNING)
        val line = when (val reply = companionRepository.reply(elderName(), history.dropWhile { it.speaker == Speaker.SAATHI })) {
            is Result.Success -> {
                setStep(StepKind.REPLY, StepStatus.DONE, reply.data.source.toUiText())
                reply.data.text
            }
            is Result.Error -> {
                setStep(StepKind.REPLY, StepStatus.FAILED)
                _state.update { it.copy(error = reply.error.toCompanionUiText()) }
                phrases.fallbackReply(elderName())
            }
        }
        addToHistory(ChatMessage(Speaker.SAATHI, line))
        say(line)
    }

    private fun armSilenceTimer() {
        silenceTimerJob?.cancel()
        silenceTimerJob = viewModelScope.launch {
            delay(config.noResponseTimeoutMillis)
            onNoResponse()
        }
    }

    // Retry gently first; only after the last retry does the family get a low-urgency check-in.
    private fun onNoResponse() {
        listenJob?.cancel()
        if (silentRounds < config.maxRetryPrompts) {
            silentRounds++
            say(phrases.retryPrompt(elderName(), silentRounds))
            return
        }
        silentRounds = 0
        currentTurn++
        val turn = currentTurn
        _state.update {
            it.copy(
                status = VoiceStatus.IDLE,
                partialTranscript = "",
                checkInSent = true,
                steps = listOf(AgentStepUi(StepKind.CHECK_IN, StepStatus.RUNNING))
            )
        }
        viewModelScope.launch {
            val ok = try {
                escalator.onNoResponse(profile?.elderId.orEmpty())
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            if (turn == currentTurn) setStep(StepKind.CHECK_IN, if (ok) StepStatus.DONE else StepStatus.FAILED)
        }
    }

    private fun pauseConversation() {
        listenJob?.cancel()
        speakJob?.cancel()
        turnJob?.cancel()
        resetSilence()
        speechSynthesizer.stop()
        _state.update { it.copy(status = VoiceStatus.IDLE, partialTranscript = "") }
    }

    private fun resetSilence() {
        silenceTimerJob?.cancel()
        silentRounds = 0
    }

    // Teammates' classifier must never crash the conversation; unknown means LOW.
    private suspend fun classify(text: String): SafetyAssessment = try {
        safetyClassifier.classify(text)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        SafetyAssessment(SafetyLevel.LOW)
    }

    private suspend fun escalateAndSave(event: ConversationEvent): EscalationAction {
        val action = try {
            escalator.onEvent(event)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            EscalationAction.NONE
        }
        try {
            eventRepository.save(event.copy(actionTaken = action))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Dashboard misses one event; the conversation keeps going.
        }
        return action
    }

    private fun setStep(kind: StepKind, status: StepStatus, detail: UiText? = null) = _state.update { s ->
        val others = s.steps.filterNot { it.kind == kind }
        s.copy(steps = (others + AgentStepUi(kind, status, detail)).sortedBy { it.kind.ordinal })
    }

    private fun addToHistory(message: ChatMessage) {
        history += message
        while (history.size > config.historyLimit) history.removeAt(0)
    }

    private fun elderName() = profile?.name.orEmpty()

    private fun primaryContactName() = profile?.emergencyContacts?.minByOrNull { it.priority }?.name

    private fun sendEvent(event: ConversationUiEvent) {
        viewModelScope.launch { _events.send(event) }
    }

    override fun onCleared() {
        speechSynthesizer.stop()
    }
}
