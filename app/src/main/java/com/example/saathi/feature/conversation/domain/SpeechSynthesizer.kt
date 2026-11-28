package com.example.saathi.feature.conversation.domain

import com.example.saathi.core.domain.EmptyResult
import com.example.saathi.core.domain.Error

enum class SpeechSynthesisError : Error { NOT_READY, LANGUAGE_UNAVAILABLE, FAILED }

interface SpeechSynthesizer {
    // Suspends until the line has been spoken; cancelling stops the voice.
    suspend fun speak(text: String): EmptyResult<SpeechSynthesisError>
    fun stop()

    // Prepares fixed lines ahead of time so safety replies play instantly; no-op by default.
    suspend fun prefetch(lines: List<String>) = Unit
}
