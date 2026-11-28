package com.example.saathi.feature.privacy.di

import com.example.saathi.core.domain.profile.ElderProfileRepository
import com.example.saathi.feature.privacy.data.InMemoryElderProfileRepository
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

// Owner registers this feature's repositories, use cases and ViewModels here.
val privacyModule = module {
    singleOf(::InMemoryElderProfileRepository) { bind<ElderProfileRepository>() }
}
