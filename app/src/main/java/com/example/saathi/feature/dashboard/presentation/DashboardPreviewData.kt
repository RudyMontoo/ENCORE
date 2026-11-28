package com.example.saathi.feature.dashboard.presentation

import com.example.saathi.core.domain.model.EscalationAction
import com.example.saathi.core.domain.model.Mood
import com.example.saathi.core.domain.model.PrivacySettings
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.feature.dashboard.domain.AlertSummary
import com.example.saathi.feature.dashboard.domain.DayMood
import com.example.saathi.feature.dashboard.domain.SignalCount
import com.example.saathi.feature.dashboard.domain.WeeklySummary

private const val PREVIEW_WEEK_START = 1_795_996_800_000L // A fixed date so previews never change.
private const val DAY = 24 * 60 * 60 * 1000L

internal val previewMoodTrend = listOf(Mood.HAPPY, Mood.LOW, Mood.ANXIOUS, null, Mood.HAPPY, Mood.ANXIOUS, Mood.CALM)
    .mapIndexed { index, mood -> DayMood(PREVIEW_WEEK_START + index * DAY, mood) }

internal val previewConcerns = listOf(SignalCount("pain", 4), SignalCount("dizziness", 1), SignalCount("loneliness", 1))

internal val previewMediumAlert = AlertSummary(
    id = "a1",
    timestampMillis = PREVIEW_WEEK_START + 3 * DAY + 11 * 60 * 60 * 1000L,
    level = SafetyLevel.MEDIUM,
    reason = "Sounded sad or lonely.",
    action = EscalationAction.CHECK_IN_ALERT_SENT,
    snippet = "Aaj bahut akela lag raha hai"
)

internal val previewHighAlert = AlertSummary(
    id = "a2",
    timestampMillis = PREVIEW_WEEK_START + 5 * DAY + 8 * 60 * 60 * 1000L,
    level = SafetyLevel.HIGH,
    reason = "Mentioned feeling dizzy.",
    action = EscalationAction.FAMILY_ALERT_SENT,
    snippet = "Thoda chakkar aa raha hai, baith gayi hoon"
)

internal val previewNormalWeek = WeeklySummary(
    checkedInToday = true,
    talkCount = 12,
    moodTrend = previewMoodTrend,
    concerns = previewConcerns,
    missedMedicationCount = 1,
    alerts = listOf(previewMediumAlert)
)

internal val previewHighAlertWeek = previewNormalWeek.copy(
    talkCount = 15,
    missedMedicationCount = 2,
    alerts = listOf(previewHighAlert, previewMediumAlert)
)

internal val previewRestrictedWeek = WeeklySummary(
    checkedInToday = false,
    talkCount = 9,
    alerts = listOf(previewHighAlert.copy(snippet = null)),
    privacy = PrivacySettings(allowMoodTrends = false, allowHealthConcernSummary = false, allowTranscriptSnippets = false)
)
