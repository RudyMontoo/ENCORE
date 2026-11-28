package com.example.saathi.feature.conversation.di

import com.example.saathi.BuildConfig
import com.example.saathi.feature.conversation.data.AndroidSpeechSynthesizer
import com.example.saathi.feature.conversation.data.AndroidSpeechToText
import com.example.saathi.feature.conversation.data.FallbackCompanionRepository
import com.example.saathi.feature.conversation.data.KtorChatCompletionDataSource
import com.example.saathi.feature.conversation.data.KtorSarvamTtsSource
import com.example.saathi.feature.conversation.data.MediaPlayerClipPlayer
import com.example.saathi.feature.conversation.data.ResourceSaathiPhrases
import com.example.saathi.feature.conversation.data.SarvamSpeechSynthesizer
import com.example.saathi.feature.conversation.data.openAiProvider
import com.example.saathi.feature.conversation.data.sarvamProvider
import com.example.saathi.feature.conversation.domain.CompanionRemoteDataSource
import com.example.saathi.feature.conversation.domain.CompanionRepository
import com.example.saathi.feature.conversation.domain.ConversationConfig
import com.example.saathi.feature.conversation.domain.SaathiPhrases
import com.example.saathi.feature.conversation.domain.SpeechSynthesizer
import com.example.saathi.feature.conversation.domain.SpeechToText
import com.example.saathi.feature.conversation.presentation.ConversationViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

private val SARVAM = named("sarvam")
private val OPENAI = named("openai")

val conversationModule = module {
    singleOf(::AndroidSpeechToText) { bind<SpeechToText>() }
    singleOf(::ResourceSaathiPhrases) { bind<SaathiPhrases>() }

    // Sarvam Bulbul voice, falling back to the phone's Hindi TTS; same Sarvam key as the chat.
    single<SpeechSynthesizer> {
        SarvamSpeechSynthesizer(
            source = KtorSarvamTtsSource(get(), BuildConfig.LLM_API_KEY),
            player = MediaPlayerClipPlayer(androidContext()),
            fallback = AndroidSpeechSynthesizer(androidContext())
        )
    }

    // LLM_API_KEY is the Sarvam key; OPENAI_API_KEY is the fallback.
    single<CompanionRemoteDataSource>(SARVAM) { KtorChatCompletionDataSource(get(), sarvamProvider(BuildConfig.LLM_API_KEY)) }
    single<CompanionRemoteDataSource>(OPENAI) { KtorChatCompletionDataSource(get(), openAiProvider(BuildConfig.OPENAI_API_KEY)) }
    single<CompanionRepository> { FallbackCompanionRepository(get(SARVAM), get(OPENAI)) }

    // Debug builds (the demo) wait 15 s instead of 60 s before a retry prompt.
    single { ConversationConfig(noResponseTimeoutMillis = if (BuildConfig.DEBUG) 15_000 else 60_000) }
    viewModelOf(::ConversationViewModel)
}
