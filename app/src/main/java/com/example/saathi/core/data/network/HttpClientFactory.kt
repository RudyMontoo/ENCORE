package com.example.saathi.core.data.network

import com.example.saathi.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

// One shared client for the LLM (conversation) and Telegram (escalation).
object HttpClientFactory {
    fun create(): HttpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        // Debug only; Telegram is skipped because its bot token sits in the URL path.
        if (BuildConfig.DEBUG) install(Logging) {
            level = LogLevel.INFO
            sanitizeHeader { it == HttpHeaders.Authorization }
            filter { !it.url.host.contains("telegram.org") }
        }
    }
}
