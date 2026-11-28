package com.example.saathi.feature.conversation.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object ConversationRoute

fun NavGraphBuilder.conversationGraph(onOpenDashboard: () -> Unit, onOpenPrivacy: () -> Unit) {
    composable<ConversationRoute> {
        ConversationScreen(onOpenDashboard = onOpenDashboard, onOpenPrivacy = onOpenPrivacy)
    }
}
