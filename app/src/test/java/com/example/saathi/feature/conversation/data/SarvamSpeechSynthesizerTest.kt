package com.example.saathi.feature.conversation.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import com.example.saathi.core.domain.DataError
import com.example.saathi.core.domain.EmptyResult
import com.example.saathi.core.domain.Result
import com.example.saathi.feature.conversation.domain.SpeechSynthesisError
import com.example.saathi.feature.conversation.domain.SpeechSynthesizer
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class SarvamSpeechSynthesizerTest {

    private class FakeSource(var result: Result<List<ByteArray>, DataError.Network>) : TtsAudioSource {
        override suspend fun synthesize(text: String, languageTag: String) = result
    }

    private class FakePlayer(private val results: List<Boolean>) : AudioClipPlayer {
        var played = 0
        var stopped = false
        override suspend fun play(clip: ByteArray) = results[played++]
        override fun stop() { stopped = true }
    }

    private class FakeFallback : SpeechSynthesizer {
        val spoken = mutableListOf<String>()
        var stopped = false
        override suspend fun speak(text: String): EmptyResult<SpeechSynthesisError> {
            spoken += text
            return Result.Success(Unit)
        }
        override fun stop() { stopped = true }
    }

    private val clip = byteArrayOf(1, 2, 3)

    @Test
    fun `plays the Bulbul clip and skips the phone voice`() = runTest {
        val player = FakePlayer(listOf(true))
        val fallback = FakeFallback()
        val result = SarvamSpeechSynthesizer(FakeSource(Result.Success(listOf(clip))), player, fallback).speak("नमस्ते")

        assertThat(result).isEqualTo(Result.Success(Unit))
        assertThat(player.played).isEqualTo(1)
        assertThat(fallback.spoken.isEmpty()).isTrue()
    }

    @Test
    fun `uses the phone voice when Bulbul fails`() = runTest {
        val fallback = FakeFallback()
        SarvamSpeechSynthesizer(FakeSource(Result.Error(DataError.Network.REQUEST_TIMEOUT)), FakePlayer(emptyList()), fallback)
            .speak("नमस्ते")

        assertThat(fallback.spoken).isEqualTo(listOf("नमस्ते"))
    }

    @Test
    fun `uses the phone voice when the first clip cannot play`() = runTest {
        val fallback = FakeFallback()
        SarvamSpeechSynthesizer(FakeSource(Result.Success(listOf(clip))), FakePlayer(listOf(false)), fallback).speak("नमस्ते")

        assertThat(fallback.spoken).isEqualTo(listOf("नमस्ते"))
    }

    @Test
    fun `never repeats the line once part of it was heard`() = runTest {
        val fallback = FakeFallback()
        SarvamSpeechSynthesizer(FakeSource(Result.Success(listOf(clip, clip))), FakePlayer(listOf(true, false)), fallback)
            .speak("नमस्ते")

        assertThat(fallback.spoken.isEmpty()).isTrue()
    }

    @Test
    fun `prefetched line plays without asking Sarvam again`() = runTest {
        var requests = 0
        val source = object : TtsAudioSource {
            override suspend fun synthesize(text: String, languageTag: String): Result<List<ByteArray>, DataError.Network> {
                requests++
                return Result.Success(listOf(clip))
            }
        }
        val player = FakePlayer(listOf(true))
        val voice = SarvamSpeechSynthesizer(source, player, FakeFallback())

        voice.prefetch(listOf("घबराइए मत", "घबराइए मत"))
        voice.speak("घबराइए मत")

        assertThat(requests).isEqualTo(1)
        assertThat(player.played).isEqualTo(1)
    }

    @Test
    fun `stop silences both voices`() {
        val player = FakePlayer(emptyList())
        val fallback = FakeFallback()
        SarvamSpeechSynthesizer(FakeSource(Result.Success(emptyList())), player, fallback).stop()

        assertThat(player.stopped && fallback.stopped).isTrue()
    }
}
