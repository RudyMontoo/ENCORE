package com.example.saathi.feature.conversation.presentation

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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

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

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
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
        val event = backgroundScope.launch { assertEquals(ConversationUiEvent.RequestMicPermission, vm.events.first()) }
        vm.onAction(ConversationAction.OnMicClick)
        runCurrent()
        assertTrue(event.isCompleted)
    }

    @Test
    fun `granting permission greets the elder and starts listening`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.start()

        assertEquals(listOf("greeting:Kamla Devi"), voice.spoken)
        assertTrue(vm.state.value.hasStarted)
        assertEquals(VoiceStatus.LISTENING, vm.state.value.status)
        assertEquals("Kamla Devi", vm.state.value.elderName)
    }

    @Test
    fun `greeting and emergency lines are prepared as soon as the profile loads`() = runTest(dispatcher) {
        viewModel()

        assertEquals("greeting:Kamla Devi", voice.prefetched.first())
        assertTrue("emergency:HIGH:Rahul" in voice.prefetched)
        assertTrue("emergency:CRITICAL:Rahul" in voice.prefetched)
        assertTrue(voice.spoken.isEmpty())
    }

    @Test
    fun `denied permission shows an error and does not start`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(ConversationAction.OnMicPermissionResult(granted = false))

        assertNotNull(vm.state.value.error)
        assertFalse(vm.state.value.hasStarted)
        assertTrue(voice.spoken.isEmpty())
    }

    @Test
    fun `normal message is classified, escalated, saved and answered by the AI`() = runTest(dispatcher) {
        speech.queue(SpeechEvent.Partial("aaj"), SpeechEvent.Final("aaj khichdi khayi"))
        val vm = viewModel()
        vm.start()

        val state = vm.state.value
        assertEquals("aaj khichdi khayi", state.elderLine)
        assertEquals(listOf("greeting:Kamla Devi", "reply"), voice.spoken)
        assertEquals("aaj khichdi khayi", escalator.events.single().transcriptSnippet)
        assertEquals("elder_001", events.saved.single().elderId)
        assertEquals(StepStatus.DONE, state.step(StepKind.REPLY)?.status)
        assertEquals(StepStatus.SKIPPED, state.step(StepKind.ALERT)?.status)
        assertNull(state.alert)
        assertEquals(VoiceStatus.LISTENING, state.status)
    }

    @Test
    fun `AI history never starts with Saathi's greeting`() = runTest(dispatcher) {
        speech.queue(SpeechEvent.Final("namaste"))
        val vm = viewModel()
        vm.start()

        val sent = companion.calls.single()
        assertEquals(Speaker.ELDER, sent.first().speaker)
    }

    @Test
    fun `high risk message speaks the fixed emergency line and alerts family`() = runTest(dispatcher) {
        classifier.levels["chakkar aa raha hai"] = SafetyLevel.HIGH
        escalator.action = EscalationAction.FAMILY_ALERT_SENT
        speech.queue(SpeechEvent.Final("chakkar aa raha hai"))
        val vm = viewModel()
        vm.start()

        val state = vm.state.value
        assertTrue(companion.calls.isEmpty())
        assertEquals("emergency:HIGH:Rahul", voice.spoken.last())
        assertEquals(AlertStatus.SENT, state.alert?.status)
        assertEquals("Rahul", state.alert?.contactName)
        assertEquals(EscalationAction.FAMILY_ALERT_SENT, events.saved.single().actionTaken)
        assertEquals(StepStatus.DONE, state.step(StepKind.ALERT)?.status)
    }

    @Test
    fun `alert banner says not sent when escalation does not alert anyone`() = runTest(dispatcher) {
        classifier.levels["gir gayi"] = SafetyLevel.HIGH
        escalator.action = EscalationAction.NONE
        speech.queue(SpeechEvent.Final("gir gayi"))
        val vm = viewModel()
        vm.start()

        assertEquals(AlertStatus.NOT_SENT, vm.state.value.alert?.status)
        assertEquals(StepStatus.FAILED, vm.state.value.step(StepKind.ALERT)?.status)
    }

    @Test
    fun `saved snippet is cut to the snippet limit`() = runTest(dispatcher) {
        val longText = "a".repeat(300)
        speech.queue(SpeechEvent.Final(longText))
        val vm = viewModel()
        vm.start()

        assertEquals(config.snippetLimit, events.saved.single().transcriptSnippet.length)
    }

    @Test
    fun `AI failure falls back to a fixed line and shows an error`() = runTest(dispatcher) {
        companion.result = Result.Error(DataError.Network.NO_INTERNET)
        speech.queue(SpeechEvent.Final("kaise ho"))
        val vm = viewModel()
        vm.start()

        assertEquals("fallback", voice.spoken.last())
        assertNotNull(vm.state.value.error)
        assertEquals(StepStatus.FAILED, vm.state.value.step(StepKind.REPLY)?.status)
    }

    @Test
    fun `broken classifier is treated as low risk and the chat continues`() = runTest(dispatcher) {
        classifier.throwOnClassify = true
        speech.queue(SpeechEvent.Final("theek hoon"))
        val vm = viewModel()
        vm.start()

        assertEquals("reply", voice.spoken.last())
        assertEquals(SafetyLevel.LOW, events.saved.single().safety.level)
    }

    @Test
    fun `silence gives two gentle retries, then a family check-in`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.start()

        advanceTimeBy(config.noResponseTimeoutMillis + 1)
        assertEquals("retry:1", voice.spoken.last())
        advanceTimeBy(config.noResponseTimeoutMillis + 1)
        assertEquals("retry:2", voice.spoken.last())
        assertTrue(escalator.noResponseCalls.isEmpty())

        advanceTimeBy(config.noResponseTimeoutMillis + 1)
        assertEquals(listOf("elder_001"), escalator.noResponseCalls)
        assertTrue(vm.state.value.checkInSent)
        assertEquals(VoiceStatus.IDLE, vm.state.value.status)
        assertEquals(StepStatus.DONE, vm.state.value.step(StepKind.CHECK_IN)?.status)
    }

    @Test
    fun `recognizer timeouts keep listening until the no-response timer fires`() = runTest(dispatcher) {
        speech.queue(SpeechEvent.Failed(SpeechError.NO_SPEECH))
        speech.queue(SpeechEvent.Failed(SpeechError.NO_SPEECH))
        val vm = viewModel()
        vm.start()

        advanceTimeBy(config.relistenDelayMillis * 3)
        assertEquals(3, speech.listenCount)
        assertEquals(VoiceStatus.LISTENING, vm.state.value.status)
    }

    @Test
    fun `speaking resets the silence count`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.start()
        advanceTimeBy(config.noResponseTimeoutMillis + 1)
        assertEquals("retry:1", voice.spoken.last())

        speech.queue(SpeechEvent.Final("haan theek hoon"))
        vm.onAction(ConversationAction.OnMicClick) // stop the current (silent) session
        vm.onAction(ConversationAction.OnMicPermissionResult(granted = true))
        assertEquals("reply", voice.spoken.last())

        advanceTimeBy(config.noResponseTimeoutMillis + 1)
        assertEquals("retry:1", voice.spoken.last())
    }

    @Test
    fun `mic hardware errors stop the timer instead of alerting family`() = runTest(dispatcher) {
        speech.queue(SpeechEvent.Failed(SpeechError.NOT_AVAILABLE))
        val vm = viewModel()
        vm.start()

        advanceTimeBy(config.noResponseTimeoutMillis * 5)
        assertTrue(escalator.noResponseCalls.isEmpty())
        assertNotNull(vm.state.value.error)
        assertEquals(VoiceStatus.IDLE, vm.state.value.status)
    }

    @Test
    fun `leaving the screen stops listening and the timer`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.start()
        vm.onAction(ConversationAction.OnScreenStopped)

        advanceTimeBy(config.noResponseTimeoutMillis * 5)
        assertEquals(VoiceStatus.IDLE, vm.state.value.status)
        assertEquals(listOf("greeting:Kamla Devi"), voice.spoken)
    }

    @Test
    fun `family and privacy buttons send navigation events`() = runTest(dispatcher) {
        val vm = viewModel()
        val received = mutableListOf<ConversationUiEvent>()
        backgroundScope.launch { vm.events.collect { received += it } }

        vm.onAction(ConversationAction.OnFamilyClick)
        vm.onAction(ConversationAction.OnPrivacyClick)
        runCurrent()

        assertEquals(listOf(ConversationUiEvent.OpenDashboard, ConversationUiEvent.OpenPrivacy), received)
    }
}
