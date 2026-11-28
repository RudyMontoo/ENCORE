package com.example.saathi.feature.conversation.domain

import com.example.saathi.core.domain.Error
import kotlinx.coroutines.flow.Flow

enum class SpeechError : Error { NO_SPEECH, NO_PERMISSION, NOT_AVAILABLE, LANGUAGE_UNAVAILABLE, NETWORK, BUSY, UNKNOWN }

sealed interface SpeechEvent {
    data class Partial(val text: String) : SpeechEvent
    data class Final(val text: String) : SpeechEvent
    data class Failed(val error: SpeechError) : SpeechEvent
}

// One listening session; the flow completes after a Final or Failed event. Audio is never stored.
interface SpeechToText {
    fun listen(languageTag: String): Flow<SpeechEvent>
}
