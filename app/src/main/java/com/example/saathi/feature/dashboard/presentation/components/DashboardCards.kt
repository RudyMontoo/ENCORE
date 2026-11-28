package com.example.saathi.feature.dashboard.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.saathi.R
import com.example.saathi.core.designsystem.theme.SaathiTheme
import com.example.saathi.core.domain.model.PrivacySettings
import com.example.saathi.feature.dashboard.domain.AlertSummary
import com.example.saathi.feature.dashboard.domain.DayMood
import com.example.saathi.feature.dashboard.domain.SignalCount
import com.example.saathi.feature.dashboard.presentation.actionLabel
import com.example.saathi.feature.dashboard.presentation.levelColors
import com.example.saathi.feature.dashboard.presentation.levelLabel
import com.example.saathi.feature.dashboard.presentation.moodEmoji
import com.example.saathi.feature.dashboard.presentation.moodLabel
import com.example.saathi.feature.dashboard.presentation.previewConcerns
import com.example.saathi.feature.dashboard.presentation.previewHighAlert
import com.example.saathi.feature.dashboard.presentation.previewMediumAlert
import com.example.saathi.feature.dashboard.presentation.previewMoodTrend
import com.example.saathi.feature.dashboard.presentation.signalLabel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val HINDI = Locale.forLanguageTag("hi-IN")

@Composable
fun DashboardCard(
    title: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() }
            )
            content()
        }
    }
}

@Composable
fun StatCard(title: String, value: String, modifier: Modifier = Modifier, isWarning: Boolean = false) {
    DashboardCard(
        title = title,
        modifier = modifier,
        containerColor = if (isWarning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer
    ) {
        Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MoodTrendCard(days: List<DayMood>, modifier: Modifier = Modifier) {
    val weekday = remember { SimpleDateFormat("EEE", HINDI) }
    DashboardCard(title = stringResource(R.string.dashboard_mood_title), modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEach { day ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {}
                ) {
                    Text(weekday.format(Date(day.dayStartMillis)), fontSize = 16.sp)
                    Text(
                        text = day.mood?.let(::moodEmoji) ?: "—",
                        fontSize = 30.sp,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                    Text(
                        text = day.mood?.let { moodLabel(it) } ?: stringResource(R.string.dashboard_mood_no_talk),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ConcernsCard(concerns: List<SignalCount>, modifier: Modifier = Modifier) {
    DashboardCard(title = stringResource(R.string.dashboard_concerns_title), modifier = modifier) {
        if (concerns.isEmpty()) {
            Text(stringResource(R.string.dashboard_concerns_none), fontSize = 20.sp)
        }
        concerns.forEach { concern ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(signalLabel(concern.signal), fontSize = 20.sp)
                Text(
                    stringResource(R.string.dashboard_concern_count, concern.count),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun InsightCard(topConcern: SignalCount?, modifier: Modifier = Modifier) {
    DashboardCard(
        title = stringResource(R.string.dashboard_insight_title),
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = topConcern?.let {
                stringResource(R.string.dashboard_insight_line, signalLabel(it.signal), it.count)
            } ?: stringResource(R.string.dashboard_insight_quiet),
            fontSize = 22.sp
        )
    }
}

@Composable
fun AlertsCard(alerts: List<AlertSummary>, modifier: Modifier = Modifier) {
    DashboardCard(title = stringResource(R.string.dashboard_alerts_title), modifier = modifier) {
        if (alerts.isEmpty()) {
            Text(stringResource(R.string.dashboard_alerts_none), fontSize = 20.sp)
        }
        alerts.forEach { AlertRow(it) }
    }
}

@Composable
private fun AlertRow(alert: AlertSummary) {
    val time = remember { SimpleDateFormat("EEE, h:mm a", HINDI) }
    val (container, content) = levelColors(alert.level)
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(levelLabel(alert.level), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(time.format(Date(alert.timestampMillis)), fontSize = 16.sp)
            }
            if (alert.reason.isNotBlank()) Text(alert.reason, fontSize = 18.sp)
            Text(actionLabel(alert.action), fontSize = 16.sp)
            alert.snippet?.let {
                Text(stringResource(R.string.dashboard_alert_snippet, it), fontSize = 16.sp, fontStyle = FontStyle.Italic)
            }
        }
    }
}

@Composable
fun PrivacyCard(privacy: PrivacySettings, modifier: Modifier = Modifier) {
    val on = stringResource(R.string.dashboard_privacy_on)
    val off = stringResource(R.string.dashboard_privacy_off)
    DashboardCard(title = stringResource(R.string.dashboard_privacy_title), modifier = modifier) {
        PrivacyRow(stringResource(R.string.dashboard_privacy_mood), if (privacy.allowMoodTrends) on else off)
        PrivacyRow(stringResource(R.string.dashboard_privacy_health), if (privacy.allowHealthConcernSummary) on else off)
        PrivacyRow(stringResource(R.string.dashboard_privacy_snippets), if (privacy.allowTranscriptSnippets) on else off)
        PrivacyRow(
            stringResource(R.string.dashboard_privacy_audio),
            stringResource(if (privacy.storeRawAudio) R.string.dashboard_privacy_audio_on else R.string.dashboard_privacy_audio_off)
        )
        HorizontalDivider()
        Text(stringResource(R.string.dashboard_privacy_note), fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PrivacyRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 18.sp)
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Preview
@Composable
private fun StatCardPreview() {
    SaathiTheme { StatCard(title = "आज की बातचीत", value = "हो गई ✓") }
}

@Preview
@Composable
private fun StatCardWarningPreview() {
    SaathiTheme { StatCard(title = "आज की बातचीत", value = "अभी तक नहीं हुई", isWarning = true) }
}

@Preview
@Composable
private fun MoodTrendCardPreview() {
    SaathiTheme { MoodTrendCard(previewMoodTrend) }
}

@Preview
@Composable
private fun ConcernsCardPreview() {
    SaathiTheme { ConcernsCard(previewConcerns) }
}

@Preview
@Composable
private fun ConcernsCardEmptyPreview() {
    SaathiTheme { ConcernsCard(emptyList()) }
}

@Preview
@Composable
private fun InsightCardPreview() {
    SaathiTheme { InsightCard(previewConcerns.first()) }
}

@Preview
@Composable
private fun InsightCardQuietPreview() {
    SaathiTheme { InsightCard(null) }
}

@Preview
@Composable
private fun AlertsCardPreview() {
    SaathiTheme { AlertsCard(listOf(previewHighAlert, previewMediumAlert)) }
}

@Preview
@Composable
private fun AlertsCardNoSnippetPreview() {
    SaathiTheme { AlertsCard(listOf(previewHighAlert.copy(snippet = null))) }
}

@Preview
@Composable
private fun AlertsCardEmptyPreview() {
    SaathiTheme { AlertsCard(emptyList()) }
}

@Preview
@Composable
private fun PrivacyCardPreview() {
    SaathiTheme { PrivacyCard(PrivacySettings()) }
}

@Preview
@Composable
private fun PrivacyCardRestrictedPreview() {
    SaathiTheme { PrivacyCard(PrivacySettings(allowMoodTrends = false, allowHealthConcernSummary = false, allowTranscriptSnippets = false)) }
}
