package com.example.saathi.feature.conversation.data

data class ChatProvider(
    val url: String,
    val model: String,
    val apiKey: String,
    val headers: Map<String, String>,
    val temperature: Double = 0.6,
    val maxTokens: Int = 200,
    val timeoutMillis: Long = 12_000
)

// sarvam-105b-conversations is Sarvam's low-latency model for voice agents (reasoning off); bad keys return 403.
fun sarvamProvider(apiKey: String) = ChatProvider(
    url = "https://api.sarvam.ai/v1/chat/completions",
    model = "sarvam-105b-conversations",
    apiKey = apiKey,
    headers = mapOf("api-subscription-key" to apiKey)
)

// Fallback only; gpt-4.1-mini shuts down on 2027-01-14, after that swap the model here.
fun openAiProvider(apiKey: String) = ChatProvider(
    url = "https://api.openai.com/v1/chat/completions",
    model = "gpt-4.1-mini",
    apiKey = apiKey,
    headers = mapOf("Authorization" to "Bearer $apiKey")
)
