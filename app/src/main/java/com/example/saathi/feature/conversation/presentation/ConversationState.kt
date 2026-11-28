package com.example.saathi.feature.conversation.presentation

import androidx.compose.runtime.Stable
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.core.presentation.UiText

enum class VoiceStatus { IDLE, LISTENING, THINKING, SPEAKING }

enum class StepKind { HEARD, SAFETY, ALERT, REPLY, CHECK_IN }

enum class StepStatus { RUNNING, DONE, SKIPPED, FAILED }

// One visible step of the agent chain, shown so judges and family can see what Saathi did.
data class AgentStepUi(val kind: StepKind, val status: StepStatus, val detail: UiText? = null)

enum class AlertStatus { SENDING, SENT, NOT_SENT }

data class AlertUi(val level: SafetyLevel, val reason: String, val contactName: String?, val status: AlertStatus)

@Stable
data class ConversationState(
    val elderName: String = "",
    val hasStarted: Boolean = false,
    val status: VoiceStatus = VoiceStatus.IDLE,
    val saathiLine: String = "",
    val elderLine: String = "",
    val partialTranscript: String = "",
    val steps: List<AgentStepUi> = emptyList(),
    val alert: AlertUi? = null,
    val checkInSent: Boolean = false,
    val error: UiText? = null
)

sealed interface ConversationAction {
    data object OnMicClick : ConversationAction
    data class OnMicPermissionResult(val granted: Boolean) : ConversationAction
    data object OnDismissError : ConversationAction
    data object OnDismissAlert : ConversationAction
    data object OnFamilyClick : ConversationAction
    data object OnPrivacyClick : ConversationAction
    data object OnScreenStopped : ConversationAction
}

// Named ConversationUiEvent because core/domain already has a ConversationEvent model.
sealed interface ConversationUiEvent {
    data object RequestMicPermission : ConversationUiEvent
    data object OpenDashboard : ConversationUiEvent
    data object OpenPrivacy : ConversationUiEvent
}
