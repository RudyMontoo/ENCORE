package com.example.saathi.feature.escalation.di

import com.example.saathi.core.domain.escalation.Escalator
import com.example.saathi.core.domain.profile.ElderProfileRepository
import com.example.saathi.feature.escalation.data.AndroidEscalationMessageFactory
import com.example.saathi.feature.escalation.data.LocalAlertNotifier
import com.example.saathi.feature.escalation.data.TieredEscalator
import com.example.saathi.feature.escalation.domain.AlertNotifier
import com.example.saathi.feature.escalation.domain.EscalationMessageFactory
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val escalationModule = module {
    single<AlertNotifier> { LocalAlertNotifier(androidContext()) }
    single<EscalationMessageFactory> { AndroidEscalationMessageFactory(androidContext()) }
    single<Escalator> { TieredEscalator(get(), get<ElderProfileRepository>(), get()) }
}
