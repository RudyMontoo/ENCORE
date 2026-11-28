package com.example.saathi.feature.conversation.domain

data class ConversationConfig(
    val noResponseTimeoutMillis: Long = 60_000,
    val maxRetryPrompts: Int = 2,
    val relistenDelayMillis: Long = 400,
    val historyLimit: Int = 12,
    val snippetLimit: Int = 120,
    val languageTag: String = "hi-IN"
)
