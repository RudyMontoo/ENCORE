package com.example.saathi.feature.conversation.presentation

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.example.saathi.core.domain.DataError
import com.example.saathi.core.domain.Result
import com.example.saathi.core.domain.model.EscalationAction
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.feature.conversation.domain.ConversationConfig
import com.example.saathi.feature.conversation.domain.Speaker
import com.example.saathi.feature.conversation.domain.SpeechError
import com.example.saathi.feature.conversation.domain.SpeechEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val speech = FakeSpeechToText()
    private val voice = FakeSpeechSynthesizer()
    private val companion = FakeCompanionRepository()
    private val classifier = FakeSafetyClassifier()
    private val escalator = FakeEscalator()
    private val events = FakeEventRepository()
    private val config = ConversationConfig(noResponseTimeoutMillis = 1_000, relistenDelayMillis = 100)

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = ConversationViewModel(
        speechToText = speech,
        speechSynthesizer = voice,
        companionRepository = companion,
        safetyClassifier = classifier,
        escalator = escalator,
        eventRepository = events,
        profileRepository = FakeProfileRepository(),
        phrases = FakePhrases(),
        config = config
    )

    private fun ConversationViewModel.start() {
        onAction(ConversationAction.OnMicClick)
        onAction(ConversationAction.OnMicPermissionResult(granted = true))
    }

    private fun ConversationState.step(kind: StepKind) = steps.firstOrNull { it.kind == kind }

    @Test
    fun `first mic tap asks for the microphone permission`() = runTest(dispatcher) {
        val vm = viewModel()
        val event = backgroundScope.launch { assertThat(vm.events.first()).isEqualTo(ConversationUiEvent.RequestMicPermission) }
        vm.onAction(ConversationAction.OnMicClick)
        runCurrent()
        assertThat(event.isCompleted).isTrue()
    }

    @Test
    fun `granting permission greets the elder and starts listening`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.start()

        assertThat(voice.spoken).isEqualTo(listOf("greeting:Kamla Devi"))
        assertThat(vm.state.value.hasStarted).isTrue()
        assertThat(vm.state.value.status).isEqualTo(VoiceStatus.LISTENING)
        assertThat(vm.state.value.elderName).isEqualTo("Kamla Devi")
    }

    @Test
    fun `greeting and emergency lines are prepared as soon as the profile loads`() = runTest(dispatcher) {
        viewModel()

        assertThat(voice.prefetched.first()).isEqualTo("greeting:Kamla Devi")
        assertThat("emergency:HIGH:Rahul" in voice.prefetched).isTrue()
        assertThat("emergency:CRITICAL:Rahul" in voice.prefetched).isTrue()
        assertThat(voice.spoken.isEmpty()).isTrue()
    }

    @Test
    fun `denied permission shows an error and does not start`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(ConversationAction.OnMicPermissionResult(granted = false))

        assertThat(vm.state.value.error).isNotNull()
        assertThat(vm.state.value.hasStarted).isFalse()
        assertThat(voice.spoken.isEmpty()).isTrue()
    }

    @Test
    fun `normal message is classified, escalated, saved and answered by the AI`() = runTest(dispatcher) {
        speech.queue(SpeechEvent.Partial("aaj"), SpeechEvent.Final("aaj khichdi khayi"))
        val vm = viewModel()
        vm.start()

        val state = vm.state.value
        assertThat(state.elderLine).isEqualTo("aaj khichdi khayi")
        assertThat(voice.spoken).isEqualTo(listOf("greeting:Kamla Devi", "reply"))
        assertThat(escalator.events.single().transcriptSnippet).isEqualTo("aaj khichdi khayi")
        assertThat(events.saved.single().elderId).isEqualTo("elder_001")
        assertThat(state.step(StepKind.REPLY)?.status).isEqualTo(StepStatus.DONE)
        assertThat(state.step(StepKind.ALERT)?.status).isEqualTo(StepStatus.SKIPPED)
        assertThat(state.alert).isNull()
        assertThat(state.status).isEqualTo(VoiceStatus.LISTENING)
    }

    @Test
    fun `AI history never starts with Saathi's greeting`() = runTest(dispatcher) {
        speech.queue(SpeechEvent.Final("namaste"))
        val vm = viewModel()
        vm.start()

        val sent = companion.calls.single()
        assertThat(sent.first().speaker).isEqualTo(Speaker.ELDER)
    }

    @Test
    fun `high risk message speaks the fixed emergency line and alerts family`() = runTest(dispatcher) {
        classifier.levels["chakkar aa raha hai"] = SafetyLevel.HIGH
        escalator.action = EscalationAction.FAMILY_ALERT_SENT
        speech.queue(SpeechEvent.Final("chakkar aa raha hai"))
        val vm = viewModel()
        vm.start()

        val state = vm.state.value
        assertThat(companion.calls.isEmpty()).isTrue()
        assertThat(voice.spoken.last()).isEqualTo("emergency:HIGH:Rahul")
        assertThat(state.alert?.status).isEqualTo(AlertStatus.SENT)
        assertThat(state.alert?.contactName).isEqualTo("Rahul")
        assertThat(events.saved.single().actionTaken).isEqualTo(EscalationAction.FAMILY_ALERT_SENT)
        assertThat(state.step(StepKind.ALERT)?.status).isEqualTo(StepStatus.DONE)
    }

    @Test
    fun `alert banner says not sent when escalation does not alert anyone`() = runTest(dispatcher) {
        classifier.levels["gir gayi"] = SafetyLevel.HIGH
        escalator.action = EscalationAction.NONE
        speech.queue(SpeechEvent.Final("gir gayi"))
        val vm = viewModel()
        vm.start()

        assertThat(vm.state.value.alert?.status).isEqualTo(AlertStatus.NOT_SENT)
        assertThat(vm.state.value.step(StepKind.ALERT)?.status).isEqualTo(StepStatus.FAILED)
    }

    @Test
    fun `saved snippet is cut to the snippet limit`() = runTest(dispatcher) {
        val longText = "a".repeat(300)
        speech.queue(SpeechEvent.Final(longText))
        val vm = viewModel()
        vm.start()

        assertThat(events.saved.single().transcriptSnippet.length).isEqualTo(config.snippetLimit)
    }

    @Test
    fun `AI failure falls back to a fixed line and shows an error`() = runTest(dispatcher) {
        companion.result = Result.Error(DataError.Network.NO_INTERNET)
        speech.queue(SpeechEvent.Final("kaise ho"))
        val vm = viewModel()
        vm.start()

        assertThat(voice.spoken.last()).isEqualTo("fallback")
        assertThat(vm.state.value.error).isNotNull()
        assertThat(vm.state.value.step(StepKind.REPLY)?.status).isEqualTo(StepStatus.FAILED)
    }

    @Test
    fun `broken classifier is treated as low risk and the chat continues`() = runTest(dispatcher) {
        classifier.throwOnClassify = true
        speech.queue(SpeechEvent.Final("theek hoon"))
        val vm = viewModel()
        vm.start()

        assertThat(voice.spoken.last()).isEqualTo("reply")
        assertThat(events.saved.single().safety.level).isEqualTo(SafetyLevel.LOW)
    }

    @Test
    fun `silence gives two gentle retries, then a family check-in`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.start()

        advanceTimeBy(config.noResponseTimeoutMillis + 1)
        assertThat(voice.spoken.last()).isEqualTo("retry:1")
        advanceTimeBy(config.noResponseTimeoutMillis + 1)
        assertThat(voice.spoken.last()).isEqualTo("retry:2")
        assertThat(escalator.noResponseCalls.isEmpty()).isTrue()

        advanceTimeBy(config.noResponseTimeoutMillis + 1)
        assertThat(escalator.noResponseCalls).isEqualTo(listOf("elder_001"))
        assertThat(vm.state.value.checkInSent).isTrue()
        assertThat(vm.state.value.status).isEqualTo(VoiceStatus.IDLE)
        assertThat(vm.state.value.step(StepKind.CHECK_IN)?.status).isEqualTo(StepStatus.DONE)
    }

    @Test
    fun `recognizer timeouts keep listening until the no-response timer fires`() = runTest(dispatcher) {
        speech.queue(SpeechEvent.Failed(SpeechError.NO_SPEECH))
        speech.queue(SpeechEvent.Failed(SpeechError.NO_SPEECH))
        val vm = viewModel()
        vm.start()

        advanceTimeBy(config.relistenDelayMillis * 3)
        assertThat(speech.listenCount).isEqualTo(3)
        assertThat(vm.state.value.status).isEqualTo(VoiceStatus.LISTENING)
    }

    @Test
    fun `speaking resets the silence count`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.start()
        advanceTimeBy(config.noResponseTimeoutMillis + 1)
        assertThat(voice.spoken.last()).isEqualTo("retry:1")

        speech.queue(SpeechEvent.Final("haan theek hoon"))
        vm.onAction(ConversationAction.OnMicClick) // stop the current (silent) session
        vm.onAction(ConversationAction.OnMicPermissionResult(granted = true))
        assertThat(voice.spoken.last()).isEqualTo("reply")

        advanceTimeBy(config.noResponseTimeoutMillis + 1)
        assertThat(voice.spoken.last()).isEqualTo("retry:1")
    }

    @Test
    fun `mic hardware errors stop the timer instead of alerting family`() = runTest(dispatcher) {
        speech.queue(SpeechEvent.Failed(SpeechError.NOT_AVAILABLE))
        val vm = viewModel()
        vm.start()

        advanceTimeBy(config.noResponseTimeoutMillis * 5)
        assertThat(escalator.noResponseCalls.isEmpty()).isTrue()
        assertThat(vm.state.value.error).isNotNull()
        assertThat(vm.state.value.status).isEqualTo(VoiceStatus.IDLE)
    }

    @Test
    fun `leaving the screen stops listening and the timer`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.start()
        vm.onAction(ConversationAction.OnScreenStopped)

        advanceTimeBy(config.noResponseTimeoutMillis * 5)
        assertThat(vm.state.value.status).isEqualTo(VoiceStatus.IDLE)
        assertThat(voice.spoken).isEqualTo(listOf("greeting:Kamla Devi"))
    }

    @Test
    fun `family and privacy buttons send navigation events`() = runTest(dispatcher) {
        val vm = viewModel()
        val received = mutableListOf<ConversationUiEvent>()
        backgroundScope.launch { vm.events.collect { received += it } }

        vm.onAction(ConversationAction.OnFamilyClick)
        vm.onAction(ConversationAction.OnPrivacyClick)
        runCurrent()

        assertThat(received).isEqualTo(listOf(ConversationUiEvent.OpenDashboard, ConversationUiEvent.OpenPrivacy))
    }
}
