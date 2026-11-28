package com.example.saathi.feature.conversation.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.saathi.R
import com.example.saathi.core.designsystem.theme.SaathiTheme
import com.example.saathi.core.presentation.UiText
import com.example.saathi.feature.conversation.presentation.AgentStepUi
import com.example.saathi.feature.conversation.presentation.StepKind
import com.example.saathi.feature.conversation.presentation.StepStatus

// Live trace of the agent chain (heard → safety → alert → reply) as compact chips, so it never crowds the elder's text.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgentStepsPanel(steps: List<AgentStepUi>, modifier: Modifier = Modifier) {
    if (steps.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(R.string.steps_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            steps.forEach { StepChip(it) }
        }
    }
}

@Composable
private fun StepChip(step: AgentStepUi) {
    val colors = MaterialTheme.colorScheme
    val mark = when (step.status) {
        StepStatus.RUNNING -> "…"
        StepStatus.DONE -> "✓"
        StepStatus.SKIPPED -> "–"
        StepStatus.FAILED -> "✗"
    }
    val (container, content) = when (step.status) {
        StepStatus.DONE -> colors.secondaryContainer to colors.onSecondaryContainer
        StepStatus.FAILED -> colors.errorContainer to colors.onErrorContainer
        StepStatus.RUNNING, StepStatus.SKIPPED -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    val label = stringResource(step.kind.labelRes())
    val detail = step.detail?.asString()
    Surface(shape = RoundedCornerShape(50), color = container, contentColor = content) {
        Text(
            text = if (detail != null) "$mark $label: $detail" else "$mark $label",
            fontSize = 17.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

private fun StepKind.labelRes() = when (this) {
    StepKind.HEARD -> R.string.step_heard
    StepKind.SAFETY -> R.string.step_safety
    StepKind.ALERT -> R.string.step_alert
    StepKind.REPLY -> R.string.step_reply
    StepKind.CHECK_IN -> R.string.step_check_in
}

@Preview(showBackground = true)
@Composable
private fun AgentStepsNormalPreview() {
    SaathiTheme(dynamicColor = false) {
        AgentStepsPanel(
            listOf(
                AgentStepUi(StepKind.HEARD, StepStatus.DONE),
                AgentStepUi(StepKind.SAFETY, StepStatus.DONE, UiText.Resource(R.string.safety_low)),
                AgentStepUi(StepKind.ALERT, StepStatus.SKIPPED, UiText.Resource(R.string.step_not_needed)),
                AgentStepUi(StepKind.REPLY, StepStatus.RUNNING)
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AgentStepsEmergencyPreview() {
    SaathiTheme(dynamicColor = false) {
        AgentStepsPanel(
            listOf(
                AgentStepUi(StepKind.HEARD, StepStatus.DONE),
                AgentStepUi(StepKind.SAFETY, StepStatus.DONE, UiText.Resource(R.string.safety_high)),
                AgentStepUi(StepKind.ALERT, StepStatus.DONE),
                AgentStepUi(StepKind.REPLY, StepStatus.DONE, UiText.Resource(R.string.source_scripted))
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AgentStepsFailedPreview() {
    SaathiTheme(dynamicColor = false) {
        AgentStepsPanel(
            listOf(
                AgentStepUi(StepKind.HEARD, StepStatus.DONE),
                AgentStepUi(StepKind.SAFETY, StepStatus.DONE, UiText.Resource(R.string.safety_medium)),
                AgentStepUi(StepKind.REPLY, StepStatus.FAILED)
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AgentStepsCheckInPreview() {
    SaathiTheme(dynamicColor = false) { AgentStepsPanel(listOf(AgentStepUi(StepKind.CHECK_IN, StepStatus.DONE))) }
}
