package com.example.saathi.feature.conversation.presentation

import com.example.saathi.R
import com.example.saathi.core.domain.DataError
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.core.presentation.UiText
import com.example.saathi.feature.conversation.domain.ReplySource
import com.example.saathi.feature.conversation.domain.SpeechError
import com.example.saathi.feature.conversation.domain.SpeechSynthesisError

fun SpeechError.toUiText(): UiText = UiText.Resource(
    when (this) {
        SpeechError.NO_PERMISSION -> R.string.error_mic_permission
        SpeechError.NOT_AVAILABLE -> R.string.error_speech_not_available
        SpeechError.LANGUAGE_UNAVAILABLE -> R.string.error_speech_language
        SpeechError.NETWORK -> R.string.error_speech_network
        SpeechError.NO_SPEECH, SpeechError.BUSY, SpeechError.UNKNOWN -> R.string.error_speech_unknown
    }
)

fun SpeechSynthesisError.toUiText(): UiText = UiText.Resource(
    when (this) {
        SpeechSynthesisError.NOT_READY -> R.string.error_tts_not_ready
        SpeechSynthesisError.LANGUAGE_UNAVAILABLE -> R.string.error_tts_language
        SpeechSynthesisError.FAILED -> R.string.error_tts_failed
    }
)

fun DataError.Network.toCompanionUiText(): UiText = UiText.Resource(
    when (this) {
        DataError.Network.NO_INTERNET -> R.string.error_ai_no_internet
        DataError.Network.REQUEST_TIMEOUT -> R.string.error_ai_timeout
        DataError.Network.UNAUTHORIZED, DataError.Network.FORBIDDEN -> R.string.error_ai_key
        else -> R.string.error_ai_unknown
    }
)

fun SafetyLevel.toUiText(): UiText = UiText.Resource(
    when (this) {
        SafetyLevel.LOW -> R.string.safety_low
        SafetyLevel.MEDIUM -> R.string.safety_medium
        SafetyLevel.HIGH -> R.string.safety_high
        SafetyLevel.CRITICAL -> R.string.safety_critical
    }
)

fun ReplySource.toUiText(): UiText = UiText.Resource(
    if (this == ReplySource.PRIMARY) R.string.source_primary else R.string.source_fallback
)
