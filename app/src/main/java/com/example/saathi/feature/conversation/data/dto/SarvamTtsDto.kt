package com.example.saathi.feature.conversation.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SarvamTtsRequestDto(
    val text: String,
    @SerialName("language_code") val languageCode: String,
    val speaker: String,
    val model: String,
    val pace: Double,
    @SerialName("enable_preprocessing") val enablePreprocessing: Boolean
)

// Each entry is base64-encoded WAV audio.
@Serializable
data class SarvamTtsResponseDto(val audios: List<String> = emptyList())
