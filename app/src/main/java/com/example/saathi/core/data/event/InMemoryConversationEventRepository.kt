package com.example.saathi.core.data.event

import com.example.saathi.core.domain.event.ConversationEventRepository
import com.example.saathi.core.domain.model.ConversationEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

// shortcut: lost on app restart, phase 06 swaps in Room.
class InMemoryConversationEventRepository : ConversationEventRepository {
    private val events = MutableStateFlow<List<ConversationEvent>>(emptyList())

    override suspend fun save(event: ConversationEvent) = events.update { it + event }

    override fun observeEvents(elderId: String): Flow<List<ConversationEvent>> =
        events.map { list -> list.filter { it.elderId == elderId } }
}
