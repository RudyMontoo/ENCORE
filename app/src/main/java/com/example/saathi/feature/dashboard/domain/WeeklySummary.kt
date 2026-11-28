package com.example.saathi.feature.dashboard.domain

import com.example.saathi.core.domain.model.ConversationEvent
import com.example.saathi.core.domain.model.EscalationAction
import com.example.saathi.core.domain.model.Mood
import com.example.saathi.core.domain.model.PrivacySettings
import com.example.saathi.core.domain.model.SafetyLevel
import java.util.Calendar
import java.util.TimeZone

const val WEEK_DAYS = 7
const val MAX_ALERTS = 5

// Same tag the safety feature emits; copied because features never import each other.
const val SIGNAL_MISSED_MEDICATION = "missed_medication"

data class SignalCount(val signal: String, val count: Int)

// mood is null on days with no conversation.
data class DayMood(val dayStartMillis: Long, val mood: Mood?)

// snippet is null unless the elder allowed transcript snippets.
data class AlertSummary(
    val id: String,
    val timestampMillis: Long,
    val level: SafetyLevel,
    val reason: String,
    val action: EscalationAction,
    val snippet: String?
)

// A null field means the elder's privacy settings hide it from family.
data class WeeklySummary(
    val checkedInToday: Boolean = false,
    val talkCount: Int = 0,
    val moodTrend: List<DayMood>? = null,
    val concerns: List<SignalCount>? = null,
    val missedMedicationCount: Int? = null,
    val alerts: List<AlertSummary> = emptyList(),
    val privacy: PrivacySettings = PrivacySettings()
) {
    val topConcern: SignalCount? get() = concerns?.firstOrNull()
}

// "This week" is today plus the six days before it, in the phone's time zone.
fun summarizeWeek(
    events: List<ConversationEvent>,
    privacy: PrivacySettings,
    nowMillis: Long,
    timeZone: TimeZone
): WeeklySummary {
    val dayStarts = weekDayStarts(nowMillis, timeZone)
    val week = events
        .filter { it.timestampMillis in dayStarts.first()..nowMillis }
        .sortedBy { it.timestampMillis }
    val signalCounts = week
        .flatMap { it.safety.signals.distinct() }
        .groupingBy { it }
        .eachCount()

    return WeeklySummary(
        checkedInToday = week.any { it.timestampMillis >= dayStarts.last() },
        talkCount = week.size,
        moodTrend = if (privacy.allowMoodTrends) moodPerDay(week, dayStarts) else null,
        concerns = if (privacy.allowHealthConcernSummary) {
            signalCounts
                .filterKeys { it != SIGNAL_MISSED_MEDICATION }
                .map { (signal, count) -> SignalCount(signal, count) }
                .sortedWith(compareByDescending<SignalCount> { it.count }.thenBy { it.signal })
        } else null,
        missedMedicationCount = if (privacy.allowHealthConcernSummary) signalCounts[SIGNAL_MISSED_MEDICATION] ?: 0 else null,
        alerts = week
            .filter { it.actionTaken != EscalationAction.NONE }
            .asReversed()
            .take(MAX_ALERTS)
            .map {
                AlertSummary(
                    id = it.id,
                    timestampMillis = it.timestampMillis,
                    level = it.safety.level,
                    reason = it.safety.reason,
                    action = it.actionTaken,
                    snippet = it.transcriptSnippet.takeIf { s -> privacy.allowTranscriptSnippets && s.isNotBlank() }
                )
            },
        privacy = privacy
    )
}

// Start of each of the last WEEK_DAYS days, oldest first; Calendar keeps DST days correct on API 24.
fun weekDayStarts(nowMillis: Long, timeZone: TimeZone): List<Long> {
    val calendar = Calendar.getInstance(timeZone).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -(WEEK_DAYS - 1))
    }
    return List(WEEK_DAYS) { index ->
        if (index > 0) calendar.add(Calendar.DAY_OF_YEAR, 1)
        calendar.timeInMillis
    }
}

private fun moodPerDay(sortedWeek: List<ConversationEvent>, dayStarts: List<Long>): List<DayMood> {
    val dayEnds = dayStarts.drop(1) + Long.MAX_VALUE
    return dayStarts.zip(dayEnds) { start, end ->
        val moods = sortedWeek.filter { it.timestampMillis in start until end }.map { it.safety.mood }
        DayMood(start, dominantMood(moods))
    }
}

// Most frequent mood of the day; a tie goes to the latest one.
private fun dominantMood(moodsOldestFirst: List<Mood>): Mood? =
    moodsOldestFirst.asReversed().groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
