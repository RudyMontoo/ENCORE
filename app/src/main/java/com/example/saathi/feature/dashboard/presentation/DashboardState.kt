package com.example.saathi.feature.dashboard.presentation

import androidx.compose.runtime.Stable
import com.example.saathi.feature.dashboard.domain.WeeklySummary

@Stable
data class DashboardState(
    val isLoading: Boolean = true,
    val elderName: String = "",
    val summary: WeeklySummary = WeeklySummary(),
    val showDemoButton: Boolean = false,
    val isSeeding: Boolean = false
)

sealed interface DashboardAction {
    data object OnBackClick : DashboardAction
    data object OnLoadDemoWeekClick : DashboardAction
}

sealed interface DashboardEvent {
    data object NavigateBack : DashboardEvent
}
