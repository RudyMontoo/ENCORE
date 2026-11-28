package com.example.saathi.feature.conversation.presentation

import com.example.saathi.core.domain.DataError
import com.example.saathi.core.domain.EmptyResult
import com.example.saathi.core.domain.Result
import com.example.saathi.core.domain.escalation.Escalator
import com.example.saathi.core.domain.event.ConversationEventRepository
import com.example.saathi.core.domain.model.ConversationEvent
import com.example.saathi.core.domain.model.ElderProfile
import com.example.saathi.core.domain.model.EmergencyContact
import com.example.saathi.core.domain.model.EscalationAction
import com.example.saathi.core.domain.model.PrivacySettings
import com.example.saathi.core.domain.model.SafetyAssessment
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.core.domain.profile.ElderProfileRepository
import com.example.saathi.core.domain.safety.SafetyClassifier
import com.example.saathi.feature.conversation.domain.ChatMessage
import com.example.saathi.feature.conversation.domain.CompanionReply
import com.example.saathi.feature.conversation.domain.CompanionRepository
import com.example.saathi.feature.conversation.domain.ReplySource
import com.example.saathi.feature.conversation.domain.SaathiPhrases
import com.example.saathi.feature.conversation.domain.SpeechEvent
import com.example.saathi.feature.conversation.domain.SpeechSynthesisError
import com.example.saathi.feature.conversation.domain.SpeechSynthesizer
import com.example.saathi.feature.conversation.domain.SpeechToText
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

// Each listen() plays the next scripted session; with none queued it listens forever (silence).
class FakeSpeechToText : SpeechToText {
    private val sessions = ArrayDeque<List<SpeechEvent>>()
    var listenCount = 0
        private set

    fun queue(vararg events: SpeechEvent) = sessions.addLast(events.toList())

    override fun listen(languageTag: String): Flow<SpeechEvent> {
        listenCount++
        val script = sessions.removeFirstOrNull() ?: return flow { awaitCancellation() }
        return flow { script.forEach { emit(it) } }
    }
}

class FakeSpeechSynthesizer : SpeechSynthesizer {
    val spoken = mutableListOf<String>()
    val prefetched = mutableListOf<String>()
    var result: EmptyResult<SpeechSynthesisError> = Result.Success(Unit)

    override suspend fun prefetch(lines: List<String>) {
        prefetched += lines
    }

    override suspend fun speak(text: String): EmptyResult<SpeechSynthesisError> {
        spoken += text
        return result
    }

    override fun stop() = Unit
}

class FakeCompanionRepository : CompanionRepository {
    var result: Result<CompanionReply, DataError.Network> = Result.Success(CompanionReply("reply", ReplySource.PRIMARY))
    val calls = mutableListOf<List<ChatMessage>>()

    override suspend fun reply(elderName: String, history: List<ChatMessage>): Result<CompanionReply, DataError.Network> {
        calls += history
        return result
    }
}

class FakeSafetyClassifier : SafetyClassifier {
    val levels = mutableMapOf<String, SafetyLevel>()
    var throwOnClassify = false

    override suspend fun classify(text: String): SafetyAssessment {
        if (throwOnClassify) error("classifier broke")
        val level = levels[text] ?: SafetyLevel.LOW
        return SafetyAssessment(level, reason = if (level >= SafetyLevel.HIGH) "Possible dizziness reported" else "")
    }
}

class FakeEscalator : Escalator {
    val events = mutableListOf<ConversationEvent>()
    val noResponseCalls = mutableListOf<String>()
    var action = EscalationAction.NONE

    override suspend fun onEvent(event: ConversationEvent): EscalationAction {
        events += event
        return action
    }

    override suspend fun onNoResponse(elderId: String) {
        noResponseCalls += elderId
    }
}

class FakeEventRepository : ConversationEventRepository {
    val saved = mutableListOf<ConversationEvent>()

    override suspend fun save(event: ConversationEvent) {
        saved += event
    }

    override fun observeEvents(elderId: String): Flow<List<ConversationEvent>> = flowOf(saved.toList())
}

class FakeProfileRepository : ElderProfileRepository {
    private val profile = MutableStateFlow(
        ElderProfile(
            elderId = "elder_001",
            name = "Kamla Devi",
            emergencyContacts = listOf(EmergencyContact(name = "Rahul", relation = "son", priority = 1))
        )
    )

    override fun observeProfile(): Flow<ElderProfile> = profile.map { it }
    override suspend fun updatePrivacy(settings: PrivacySettings) = Unit
    override suspend fun updateContacts(contacts: List<EmergencyContact>) = Unit
}

class FakePhrases : SaathiPhrases {
    override fun greeting(elderName: String) = "greeting:$elderName"
    override fun retryPrompt(elderName: String, attempt: Int) = "retry:$attempt"
    override fun emergencyReply(elderName: String, level: SafetyLevel, contactName: String?) = "emergency:$level:$contactName"
    override fun fallbackReply(elderName: String) = "fallback"
}
