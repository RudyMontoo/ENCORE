package com.example.saathi.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.example.saathi.feature.conversation.presentation.ConversationRoute
import com.example.saathi.feature.conversation.presentation.conversationGraph
import com.example.saathi.feature.dashboard.presentation.DashboardRoute
import com.example.saathi.feature.dashboard.presentation.dashboardGraph
import com.example.saathi.feature.privacy.presentation.PrivacyRoute
import com.example.saathi.feature.privacy.presentation.privacyGraph

@Composable
fun SaathiNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    NavHost(navController, startDestination = ConversationRoute, modifier = modifier) {
        conversationGraph(
            onOpenDashboard = { navController.navigate(DashboardRoute) },
            onOpenPrivacy = { navController.navigate(PrivacyRoute) }
        )
        dashboardGraph(onBack = { navController.popBackStack() })
        privacyGraph(onBack = { navController.popBackStack() })
    }
}
