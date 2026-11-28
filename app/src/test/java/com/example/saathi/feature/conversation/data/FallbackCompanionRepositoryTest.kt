package com.example.saathi.feature.conversation.data

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.example.saathi.core.domain.DataError
import com.example.saathi.core.domain.Result
import com.example.saathi.feature.conversation.domain.ChatMessage
import com.example.saathi.feature.conversation.domain.CompanionRemoteDataSource
import com.example.saathi.feature.conversation.domain.CompanionReply
import com.example.saathi.feature.conversation.domain.ReplySource
import com.example.saathi.feature.conversation.domain.Speaker
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class FallbackCompanionRepositoryTest {

    private class FakeSource(var result: Result<String, DataError.Network>) : CompanionRemoteDataSource {
        var calls = 0
        override suspend fun complete(systemPrompt: String, history: List<ChatMessage>): Result<String, DataError.Network> {
            calls++
            return result
        }
    }

    private val history = listOf(ChatMessage(Speaker.ELDER, "namaste"))

    @Test
    fun `uses Sarvam when it answers and never calls OpenAI`() = runTest {
        val sarvam = FakeSource(Result.Success("नमस्ते"))
        val openAi = FakeSource(Result.Success("hello"))
        val result = FallbackCompanionRepository(sarvam, openAi).reply("Kamla Devi", history)

        assertThat(result).isEqualTo(Result.Success(CompanionReply("नमस्ते", ReplySource.PRIMARY)))
        assertThat(openAi.calls).isEqualTo(0)
    }

    @Test
    fun `falls back to OpenAI when Sarvam fails`() = runTest {
        val sarvam = FakeSource(Result.Error(DataError.Network.SERVER_ERROR))
        val openAi = FakeSource(Result.Success("नमस्ते जी"))
        val result = FallbackCompanionRepository(sarvam, openAi).reply("Kamla Devi", history)

        assertThat(result).isEqualTo(Result.Success(CompanionReply("नमस्ते जी", ReplySource.FALLBACK)))
    }

    @Test
    fun `reports no internet when both fail offline`() = runTest {
        val sarvam = FakeSource(Result.Error(DataError.Network.UNKNOWN))
        val openAi = FakeSource(Result.Error(DataError.Network.NO_INTERNET))
        val result = FallbackCompanionRepository(sarvam, openAi).reply("Kamla Devi", history)

        assertThat(result).isEqualTo(Result.Error(DataError.Network.NO_INTERNET))
    }

    @Test
    fun `reports the primary error when both fail for other reasons`() = runTest {
        val sarvam = FakeSource(Result.Error(DataError.Network.TOO_MANY_REQUESTS))
        val openAi = FakeSource(Result.Error(DataError.Network.UNAUTHORIZED))
        val result = FallbackCompanionRepository(sarvam, openAi).reply("Kamla Devi", history)

        assertThat(result).isEqualTo(Result.Error(DataError.Network.TOO_MANY_REQUESTS))
    }

    @Test
    fun `cleanReply strips reasoning tags and markdown`() {
        assertThat("<think>plan</think> **नमस्ते जी**,\n कैसे हैं?".cleanReply()).isEqualTo("नमस्ते जी, कैसे हैं?")
    }
}
