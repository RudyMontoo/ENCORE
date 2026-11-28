package com.example.saathi.feature.escalation.data

import android.util.Log
import com.example.saathi.core.domain.escalation.Escalator
import com.example.saathi.core.domain.model.ConversationEvent
import com.example.saathi.core.domain.model.EscalationAction

// shortcut: only logs, Chirag replaces it in phase 04.
class StubEscalator : Escalator {
    override suspend fun onEvent(event: ConversationEvent): EscalationAction {
        Log.d("StubEscalator", "event ${event.safety.level}: ${event.transcriptSnippet}")
        return EscalationAction.NONE
    }

    override suspend fun onNoResponse(elderId: String) {
        Log.d("StubEscalator", "no response from $elderId")
    }
}
