package com.example.saathi.feature.conversation.data

import com.example.saathi.core.domain.DataError
import com.example.saathi.core.domain.Result
import com.example.saathi.feature.conversation.domain.ChatMessage
import com.example.saathi.feature.conversation.domain.CompanionReply
import com.example.saathi.feature.conversation.domain.CompanionRemoteDataSource
import com.example.saathi.feature.conversation.domain.CompanionRepository
import com.example.saathi.feature.conversation.domain.ReplySource

// Sarvam first, OpenAI if Sarvam fails or has no key.
class FallbackCompanionRepository(
    private val primary: CompanionRemoteDataSource,
    private val fallback: CompanionRemoteDataSource
) : CompanionRepository {

    override suspend fun reply(elderName: String, history: List<ChatMessage>): Result<CompanionReply, DataError.Network> {
        val prompt = CompanionPrompt.system(elderName)
        val first = primary.complete(prompt, history)
        if (first is Result.Success) return Result.Success(CompanionReply(first.data, ReplySource.PRIMARY))

        return when (val second = fallback.complete(prompt, history)) {
            is Result.Success -> Result.Success(CompanionReply(second.data, ReplySource.FALLBACK))
            is Result.Error -> Result.Error(pickError((first as Result.Error).error, second.error))
        }
    }

    // NO_INTERNET explains both failures best; otherwise report the primary provider's error.
    private fun pickError(primary: DataError.Network, fallback: DataError.Network) =
        if (fallback == DataError.Network.NO_INTERNET) fallback else primary
}
