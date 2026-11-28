package com.example.saathi.core.data.di

import com.example.saathi.core.data.event.InMemoryConversationEventRepository
import com.example.saathi.core.data.network.HttpClientFactory
import com.example.saathi.core.domain.event.ConversationEventRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val coreModule = module {
    single { HttpClientFactory.create() }
    singleOf(::InMemoryConversationEventRepository) { bind<ConversationEventRepository>() }
}
