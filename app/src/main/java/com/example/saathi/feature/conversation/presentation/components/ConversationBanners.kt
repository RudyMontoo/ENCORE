package com.example.saathi.feature.conversation.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.saathi.R
import com.example.saathi.core.designsystem.theme.SaathiTheme
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.feature.conversation.presentation.AlertStatus
import com.example.saathi.feature.conversation.presentation.AlertUi

// Shown on HIGH/CRITICAL so the elder (and the judges) see that family is being told.
@Composable
fun AlertBanner(alert: AlertUi, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val who = alert.contactName ?: stringResource(R.string.alert_family_fallback)
    val headline = when (alert.status) {
        AlertStatus.SENDING -> stringResource(R.string.alert_sending, who)
        AlertStatus.SENT -> stringResource(R.string.alert_sent, who)
        AlertStatus.NOT_SENT -> stringResource(R.string.alert_not_sent)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Assertive }
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(headline, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
            if (alert.reason.isNotBlank()) Text(alert.reason, fontSize = 18.sp, lineHeight = 26.sp)
            if (alert.level == SafetyLevel.CRITICAL) {
                Text(stringResource(R.string.alert_call_112), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            if (alert.status != AlertStatus.SENDING) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 56.dp)
                ) { Text(stringResource(R.string.conversation_dismiss), fontSize = 20.sp) }
            }
        }
    }
}

// Calm notice for errors and the no-response check-in.
@Composable
fun MessageBanner(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    onDismiss: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        contentColor = content,
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text, fontSize = 20.sp, lineHeight = 28.sp)
            if (onDismiss != null) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 56.dp)
                ) { Text(stringResource(R.string.conversation_dismiss), fontSize = 20.sp) }
            }
        }
    }
}

private val previewAlert = AlertUi(SafetyLevel.HIGH, "Possible dizziness reported", "Rahul", AlertStatus.SENT)

@Preview(showBackground = true)
@Composable
private fun AlertBannerSendingPreview() {
    SaathiTheme(dynamicColor = false) { AlertBanner(previewAlert.copy(status = AlertStatus.SENDING), onDismiss = {}) }
}

@Preview(showBackground = true)
@Composable
private fun AlertBannerSentPreview() {
    SaathiTheme(dynamicColor = false) { AlertBanner(previewAlert, onDismiss = {}) }
}

@Preview(showBackground = true)
@Composable
private fun AlertBannerNotSentPreview() {
    SaathiTheme(dynamicColor = false) { AlertBanner(previewAlert.copy(status = AlertStatus.NOT_SENT), onDismiss = {}) }
}

@Preview(showBackground = true)
@Composable
private fun AlertBannerCriticalPreview() {
    SaathiTheme(dynamicColor = false) {
        AlertBanner(previewAlert.copy(level = SafetyLevel.CRITICAL, reason = "Possible self-harm intent"), onDismiss = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun MessageBannerCheckInPreview() {
    SaathiTheme(dynamicColor = false) { MessageBanner(stringResource(R.string.check_in_sent)) }
}

@Preview(showBackground = true)
@Composable
private fun MessageBannerErrorPreview() {
    SaathiTheme(dynamicColor = false) { MessageBanner(stringResource(R.string.error_ai_no_internet), onDismiss = {}) }
}
