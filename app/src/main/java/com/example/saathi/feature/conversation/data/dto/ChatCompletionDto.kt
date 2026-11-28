package com.example.saathi.feature.conversation.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// OpenAI-style chat completion body; Sarvam accepts the same shape. Null fields are left out of the JSON.
@Serializable
data class ChatCompletionRequestDto(
    val model: String,
    val messages: List<ChatMessageDto>,
    val temperature: Double? = null,
    @SerialName("max_tokens") val maxTokens: Int? = null
)

@Serializable
data class ChatMessageDto(val role: String, val content: String)

@Serializable
data class ChatCompletionResponseDto(val choices: List<ChoiceDto> = emptyList())

@Serializable
data class ChoiceDto(val message: ResponseMessageDto? = null)

@Serializable
data class ResponseMessageDto(val content: String? = null)
