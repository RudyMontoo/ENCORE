package com.example.saathi.core.domain.event

import com.example.saathi.core.domain.model.ConversationEvent
import kotlinx.coroutines.flow.Flow

// Owner: Atul Kumar Singh (phase 06). Conversation writes, dashboard reads.
interface ConversationEventRepository {
    suspend fun save(event: ConversationEvent)
    fun observeEvents(elderId: String): Flow<List<ConversationEvent>>
}
