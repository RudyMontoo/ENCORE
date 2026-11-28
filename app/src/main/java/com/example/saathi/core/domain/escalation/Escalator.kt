package com.example.saathi.core.domain.escalation

import com.example.saathi.core.domain.model.ConversationEvent
import com.example.saathi.core.domain.model.EscalationAction

// Owner: Chirag (phase 04). Conversation calls onEvent after classifying, onNoResponse when the elder goes quiet.
interface Escalator {
    suspend fun onEvent(event: ConversationEvent): EscalationAction
    suspend fun onNoResponse(elderId: String)
}
