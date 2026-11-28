package com.example.saathi.feature.dashboard.di

import com.example.saathi.BuildConfig
import com.example.saathi.feature.dashboard.data.RepositoryDemoWeekSeeder
import com.example.saathi.feature.dashboard.domain.DemoWeekSeeder
import com.example.saathi.feature.dashboard.presentation.DashboardViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val dashboardModule = module {
    single<DemoWeekSeeder> { RepositoryDemoWeekSeeder(get()) }
    // The demo-week button only shows in debug builds.
    viewModel { DashboardViewModel(get(), get(), get(), isDebug = BuildConfig.DEBUG) }
}
