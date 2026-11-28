package com.example.saathi.feature.dashboard.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.saathi.R
import com.example.saathi.core.designsystem.theme.SaathiTheme
import com.example.saathi.core.presentation.ObserveAsEvents
import com.example.saathi.feature.dashboard.domain.WeeklySummary
import com.example.saathi.feature.dashboard.presentation.components.AlertsCard
import com.example.saathi.feature.dashboard.presentation.components.ConcernsCard
import com.example.saathi.feature.dashboard.presentation.components.DashboardCard
import com.example.saathi.feature.dashboard.presentation.components.InsightCard
import com.example.saathi.feature.dashboard.presentation.components.MoodTrendCard
import com.example.saathi.feature.dashboard.presentation.components.PrivacyCard
import com.example.saathi.feature.dashboard.presentation.components.StatCard
import org.koin.androidx.compose.koinViewModel

@Composable
fun DashboardRoot(onBack: () -> Unit, viewModel: DashboardViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            DashboardEvent.NavigateBack -> onBack()
        }
    }
    DashboardScreen(state = state, onAction = viewModel::onAction)
}

@Composable
fun DashboardScreen(state: DashboardState, onAction: (DashboardAction) -> Unit, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column {
            DashboardTopBar(elderName = state.elderName, onBackClick = { onAction(DashboardAction.OnBackClick) })
            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator()
                        Text(stringResource(R.string.dashboard_loading), fontSize = 20.sp)
                    }
                }
            } else {
                DashboardContent(state = state, onAction = onAction)
            }
        }
    }
}

@Composable
private fun DashboardTopBar(elderName: String, onBackClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onBackClick, modifier = Modifier.heightIn(min = 56.dp)) {
            Text(stringResource(R.string.dashboard_back), fontSize = 20.sp)
        }
        Column(modifier = Modifier.padding(start = 8.dp)) {
            Text(
                text = stringResource(R.string.dashboard_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() }
            )
            if (elderName.isNotBlank()) {
                Text(
                    text = stringResource(R.string.dashboard_subtitle, elderName),
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DashboardContent(state: DashboardState, onAction: (DashboardAction) -> Unit) {
    val summary = state.summary
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StatCard(
                title = stringResource(R.string.dashboard_check_in_title),
                value = stringResource(if (summary.checkedInToday) R.string.dashboard_check_in_done else R.string.dashboard_check_in_missed),
                isWarning = !summary.checkedInToday
            )
        }
        if (summary.talkCount == 0) {
            item {
                DashboardCard(title = stringResource(R.string.dashboard_talk_count_title)) {
                    Text(stringResource(R.string.dashboard_empty), fontSize = 20.sp)
                }
            }
        } else {
            item {
                StatCard(
                    title = stringResource(R.string.dashboard_talk_count_title),
                    value = stringResource(R.string.dashboard_talk_count_value, summary.talkCount)
                )
            }
            // Health cards are null when the elder chose to keep them private.
            if (summary.concerns != null) item { InsightCard(summary.topConcern) }
            summary.moodTrend?.let { item { MoodTrendCard(it) } }
            summary.concerns?.let { item { ConcernsCard(it) } }
            summary.missedMedicationCount?.let { count ->
                item {
                    StatCard(
                        title = stringResource(R.string.dashboard_missed_medicine_title),
                        value = stringResource(R.string.dashboard_missed_medicine_value, count),
                        isWarning = count > 0
                    )
                }
            }
            item { AlertsCard(summary.alerts) }
        }
        item { PrivacyCard(summary.privacy) }
        if (state.showDemoButton) {
            item {
                Button(
                    onClick = { onAction(DashboardAction.OnLoadDemoWeekClick) },
                    enabled = !state.isSeeding,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                ) {
                    Text(
                        stringResource(if (state.isSeeding) R.string.dashboard_loading_demo else R.string.dashboard_load_demo),
                        fontSize = 20.sp
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardLoadingPreview() {
    SaathiTheme { DashboardScreen(state = DashboardState(), onAction = {}) }
}

@Preview(showBackground = true)
@Composable
private fun DashboardEmptyPreview() {
    SaathiTheme {
        DashboardScreen(
            state = DashboardState(isLoading = false, elderName = "Kamla Devi", summary = WeeklySummary(), showDemoButton = true),
            onAction = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 1800)
@Composable
private fun DashboardNormalWeekPreview() {
    SaathiTheme {
        DashboardScreen(state = DashboardState(isLoading = false, elderName = "Kamla Devi", summary = previewNormalWeek), onAction = {})
    }
}

@Preview(showBackground = true, heightDp = 1900)
@Composable
private fun DashboardHighAlertPreview() {
    SaathiTheme {
        DashboardScreen(state = DashboardState(isLoading = false, elderName = "Kamla Devi", summary = previewHighAlertWeek), onAction = {})
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun DashboardPrivacyRestrictedPreview() {
    SaathiTheme {
        DashboardScreen(state = DashboardState(isLoading = false, elderName = "Kamla Devi", summary = previewRestrictedWeek), onAction = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardSeedingPreview() {
    SaathiTheme {
        DashboardScreen(
            state = DashboardState(isLoading = false, elderName = "Kamla Devi", showDemoButton = true, isSeeding = true),
            onAction = {}
        )
    }
}
