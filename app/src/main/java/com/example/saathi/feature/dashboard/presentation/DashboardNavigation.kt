package com.example.saathi.feature.dashboard.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

fun NavGraphBuilder.dashboardGraph(onBack: () -> Unit) {
    composable<DashboardRoute> {
        DashboardScreen(onBack = onBack)
    }
}
