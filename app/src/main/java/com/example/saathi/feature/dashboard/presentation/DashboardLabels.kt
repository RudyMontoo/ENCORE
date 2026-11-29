package com.example.saathi.feature.dashboard.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.example.saathi.R
import com.example.saathi.core.domain.model.EscalationAction
import com.example.saathi.core.domain.model.Mood
import com.example.saathi.core.domain.model.SafetyLevel

private val SIGNAL_LABELS = mapOf(
    "self_harm" to R.string.dashboard_signal_self_harm,
    "chest_pain" to R.string.dashboard_signal_chest_pain,
    "dizziness" to R.string.dashboard_signal_dizziness,
    "fall" to R.string.dashboard_signal_fall,
    "breathing" to R.string.dashboard_signal_breathing,
    "missed_medication" to R.string.dashboard_signal_missed_medication,
    "pain" to R.string.dashboard_signal_pain,
    "loneliness" to R.string.dashboard_signal_loneliness
)

// Unknown tags from a newer classifier still read as words instead of snake_case.
@Composable
@ReadOnlyComposable
fun signalLabel(signal: String): String =
    SIGNAL_LABELS[signal]?.let { stringResource(it) } ?: signal.replace('_', ' ')

@Composable
@ReadOnlyComposable
fun moodLabel(mood: Mood): String = stringResource(
    when (mood) {
        Mood.CALM -> R.string.dashboard_mood_calm
        Mood.HAPPY -> R.string.dashboard_mood_happy
        Mood.LOW -> R.string.dashboard_mood_low
        Mood.ANXIOUS -> R.string.dashboard_mood_anxious
        Mood.CONCERNED -> R.string.dashboard_mood_concerned
    }
)

fun moodEmoji(mood: Mood): String = when (mood) {
    Mood.CALM -> "😌"
    Mood.HAPPY -> "😊"
    Mood.LOW -> "😔"
    Mood.ANXIOUS -> "😟"
    Mood.CONCERNED -> "😰"
}

@Composable
@ReadOnlyComposable
fun levelLabel(level: SafetyLevel): String = stringResource(
    when (level) {
        SafetyLevel.LOW -> R.string.dashboard_level_low
        SafetyLevel.MEDIUM -> R.string.dashboard_level_medium
        SafetyLevel.HIGH -> R.string.dashboard_level_high
        SafetyLevel.CRITICAL -> R.string.dashboard_level_critical
    }
)

@Composable
@ReadOnlyComposable
fun actionLabel(action: EscalationAction): String = stringResource(
    when (action) {
        EscalationAction.NONE -> R.string.dashboard_action_none
        EscalationAction.LOGGED -> R.string.dashboard_action_logged
        EscalationAction.CHECK_IN_ALERT_SENT -> R.string.dashboard_action_check_in_alert_sent
        EscalationAction.FAMILY_ALERT_SENT -> R.string.dashboard_action_family_alert_sent
        EscalationAction.EMERGENCY_GUIDANCE_GIVEN -> R.string.dashboard_action_emergency_guidance_given
    }
)

@Composable
@ReadOnlyComposable
fun levelColors(level: SafetyLevel): Pair<Color, Color> = with(MaterialTheme.colorScheme) {
    when (level) {
        SafetyLevel.LOW -> surfaceVariant to onSurfaceVariant
        SafetyLevel.MEDIUM -> tertiaryContainer to onTertiaryContainer
        SafetyLevel.HIGH, SafetyLevel.CRITICAL -> errorContainer to onErrorContainer
    }
}
