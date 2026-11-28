package com.example.saathi.feature.escalation.di

import com.example.saathi.core.domain.escalation.Escalator
import com.example.saathi.feature.escalation.data.StubEscalator
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

// Owner registers this feature's repositories, use cases and ViewModels here.
val escalationModule = module {
    singleOf(::StubEscalator) { bind<Escalator>() }
}
