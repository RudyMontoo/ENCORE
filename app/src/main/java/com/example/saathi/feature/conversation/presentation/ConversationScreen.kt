package com.example.saathi.feature.conversation.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.saathi.core.designsystem.components.PlaceholderScreen
import com.example.saathi.core.designsystem.theme.SaathiTheme

@Composable
fun ConversationScreen(onOpenDashboard: () -> Unit, onOpenPrivacy: () -> Unit) {
    PlaceholderScreen("Saathi", listOf("Family Dashboard" to onOpenDashboard, "Privacy" to onOpenPrivacy))
}

@Preview
@Composable
private fun ConversationScreenPreview() {
    SaathiTheme { ConversationScreen(onOpenDashboard = {}, onOpenPrivacy = {}) }
}
