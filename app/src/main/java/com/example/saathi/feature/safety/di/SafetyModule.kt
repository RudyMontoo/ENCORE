package com.example.saathi.feature.safety.di

import com.example.saathi.core.domain.safety.SafetyClassifier
import com.example.saathi.feature.safety.data.KeywordSafetyClassifier
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

// Owner registers this feature's repositories, use cases and ViewModels here.
val safetyModule = module {
    singleOf(::KeywordSafetyClassifier) { bind<SafetyClassifier>() }
}
