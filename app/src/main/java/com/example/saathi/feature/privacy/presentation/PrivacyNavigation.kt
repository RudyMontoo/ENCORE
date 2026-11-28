package com.example.saathi.feature.privacy.presentation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object PrivacyRoute

fun NavGraphBuilder.privacyGraph(onBack: () -> Unit) {
    composable<PrivacyRoute> {
        PrivacyScreen(onBack = onBack)
    }
}
