package com.example.saathi.feature.conversation.data

import com.example.saathi.core.domain.DataError
import com.example.saathi.core.domain.Result
import com.example.saathi.feature.conversation.data.dto.ChatCompletionRequestDto
import com.example.saathi.feature.conversation.data.dto.ChatCompletionResponseDto
import com.example.saathi.feature.conversation.data.dto.ChatMessageDto
import com.example.saathi.feature.conversation.domain.ChatMessage
import com.example.saathi.feature.conversation.domain.CompanionRemoteDataSource
import com.example.saathi.feature.conversation.domain.Speaker
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

class KtorChatCompletionDataSource(
    private val httpClient: HttpClient,
    private val provider: ChatProvider
) : CompanionRemoteDataSource {

    override suspend fun complete(systemPrompt: String, history: List<ChatMessage>): Result<String, DataError.Network> {
        // No key configured: fail instantly so the fallback runs without a wasted request.
        if (provider.apiKey.isBlank()) return Result.Error(DataError.Network.UNAUTHORIZED)

        val body = ChatCompletionRequestDto(
            model = provider.model,
            messages = listOf(ChatMessageDto("system", systemPrompt)) + history.map { it.toDto() },
            temperature = provider.temperature,
            maxTokens = provider.maxTokens
        )
        val result = safeCall<ChatCompletionResponseDto>(provider.timeoutMillis) {
            httpClient.post(provider.url) {
                contentType(ContentType.Application.Json)
                provider.headers.forEach { (name, value) -> header(name, value) }
                setBody(body)
            }
        }
        return when (result) {
            is Result.Error -> result
            is Result.Success -> result.data.choices.firstOrNull()?.message?.content?.cleanReply()
                ?.takeIf { it.isNotBlank() }
                ?.let { Result.Success(it) }
                ?: Result.Error(DataError.Network.SERIALIZATION)
        }
    }
}

private fun ChatMessage.toDto() = ChatMessageDto(
    role = if (speaker == Speaker.ELDER) "user" else "assistant",
    content = text
)

// Strips reasoning tags and markdown so the TTS voice reads plain speech.
internal fun String.cleanReply(): String = replace(Regex("(?s)<think>.*?</think>"), "")
    .replace(Regex("[*#_`]"), "")
    .replace(Regex("\\s+"), " ")
    .trim()
