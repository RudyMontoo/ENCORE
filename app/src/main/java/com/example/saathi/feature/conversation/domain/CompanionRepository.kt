package com.example.saathi.feature.conversation.domain

import com.example.saathi.core.domain.DataError
import com.example.saathi.core.domain.Result

enum class ReplySource { PRIMARY, FALLBACK }

data class CompanionReply(val text: String, val source: ReplySource)

// Saathi's next line for the chat so far; tries the primary AI provider, then the fallback.
interface CompanionRepository {
    suspend fun reply(elderName: String, history: List<ChatMessage>): Result<CompanionReply, DataError.Network>
}

// One chat-completion provider (Sarvam, OpenAI).
interface CompanionRemoteDataSource {
    suspend fun complete(systemPrompt: String, history: List<ChatMessage>): Result<String, DataError.Network>
}
