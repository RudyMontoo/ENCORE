package com.example.saathi.feature.dashboard.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.saathi.core.designsystem.components.PlaceholderScreen
import com.example.saathi.core.designsystem.theme.SaathiTheme

@Composable
fun DashboardScreen(onBack: () -> Unit) {
    PlaceholderScreen("Family Dashboard", listOf("Back" to onBack))
}

@Preview
@Composable
private fun DashboardScreenPreview() {
    SaathiTheme { DashboardScreen(onBack = {}) }
}
