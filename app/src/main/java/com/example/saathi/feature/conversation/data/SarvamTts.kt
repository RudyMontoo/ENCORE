package com.example.saathi.feature.conversation.data

import android.util.Base64
import com.example.saathi.core.domain.DataError
import com.example.saathi.core.domain.Result
import com.example.saathi.feature.conversation.data.dto.SarvamTtsRequestDto
import com.example.saathi.feature.conversation.data.dto.SarvamTtsResponseDto
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

// Turns text into WAV clips; internal to the data layer, so its interface lives here.
interface TtsAudioSource {
    suspend fun synthesize(text: String, languageTag: String): Result<List<ByteArray>, DataError.Network>
}

// Sarvam Bulbul text-to-speech; roopa_hi_companion is a warm Hindi female companion voice.
class KtorSarvamTtsSource(
    private val httpClient: HttpClient,
    private val apiKey: String,
    private val speaker: String = "roopa_hi_companion",
    private val model: String = "bulbul:v4-flash",
    private val pace: Double = 0.9,
    private val timeoutMillis: Long = 6_000
) : TtsAudioSource {

    override suspend fun synthesize(text: String, languageTag: String): Result<List<ByteArray>, DataError.Network> {
        if (apiKey.isBlank()) return Result.Error(DataError.Network.UNAUTHORIZED)
        val body = SarvamTtsRequestDto(
            text = text.take(MAX_CHARS),
            languageCode = languageTag,
            speaker = speaker,
            model = model,
            pace = pace,
            enablePreprocessing = true // Reads numbers like 112 naturally.
        )
        val result = safeCall<SarvamTtsResponseDto>(timeoutMillis) {
            httpClient.post(URL) {
                contentType(ContentType.Application.Json)
                header("api-subscription-key", apiKey)
                setBody(body)
            }
        }
        return when (result) {
            is Result.Error -> result
            is Result.Success -> {
                val clips = result.data.audios.mapNotNull { encoded ->
                    runCatching { Base64.decode(encoded, Base64.DEFAULT) }.getOrNull()?.takeIf { it.isNotEmpty() }
                }
                if (clips.isEmpty()) Result.Error(DataError.Network.SERIALIZATION) else Result.Success(clips)
            }
        }
    }

    private companion object {
        const val URL = "https://api.sarvam.ai/text-to-speech"
        const val MAX_CHARS = 2_500
    }
}
