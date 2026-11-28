package com.example.saathi.core.domain.model

enum class EscalationAction { NONE, LOGGED, CHECK_IN_ALERT_SENT, FAMILY_ALERT_SENT, EMERGENCY_GUIDANCE_GIVEN }

// One elder utterance after classification; only a short snippet is kept, never raw audio.
data class ConversationEvent(
    val id: String,
    val elderId: String,
    val timestampMillis: Long,
    val transcriptSnippet: String,
    val safety: SafetyAssessment,
    val actionTaken: EscalationAction = EscalationAction.NONE
)
