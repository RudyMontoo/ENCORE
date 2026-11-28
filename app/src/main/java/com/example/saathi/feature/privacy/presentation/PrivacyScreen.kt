package com.example.saathi.feature.privacy.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.saathi.core.designsystem.components.PlaceholderScreen
import com.example.saathi.core.designsystem.theme.SaathiTheme

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    PlaceholderScreen("Privacy", listOf("Back" to onBack))
}

@Preview
@Composable
private fun PrivacyScreenPreview() {
    SaathiTheme { PrivacyScreen(onBack = {}) }
}
