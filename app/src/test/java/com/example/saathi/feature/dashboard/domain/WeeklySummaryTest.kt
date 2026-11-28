package com.example.saathi.feature.dashboard.domain

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.example.saathi.core.domain.model.ConversationEvent
import com.example.saathi.core.domain.model.EscalationAction
import com.example.saathi.core.domain.model.Mood
import com.example.saathi.core.domain.model.PrivacySettings
import com.example.saathi.core.domain.model.SafetyAssessment
import com.example.saathi.core.domain.model.SafetyLevel
import org.junit.jupiter.api.Test
import java.util.Calendar
import java.util.TimeZone

private val IST: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")
private const val HOUR = 60 * 60 * 1000L
private const val DAY = 24 * HOUR

// 29 Nov 2026, 15:00 IST.
internal val NOW: Long = Calendar.getInstance(IST).apply {
    clear()
    set(2026, Calendar.NOVEMBER, 29, 15, 0, 0)
}.timeInMillis

private val TODAY_START = NOW - 15 * HOUR

internal fun event(
    atMillis: Long,
    level: SafetyLevel = SafetyLevel.LOW,
    signals: List<String> = emptyList(),
    mood: Mood = Mood.CALM,
    action: EscalationAction = EscalationAction.NONE,
    snippet: String = "snippet",
    elderId: String = "elder_001"
) = ConversationEvent(
    id = "e$atMillis",
    elderId = elderId,
    timestampMillis = atMillis,
    transcriptSnippet = snippet,
    safety = SafetyAssessment(level, signals, "reason", mood),
    actionTaken = action
)

class WeeklySummaryTest {

    private fun summary(events: List<ConversationEvent>, privacy: PrivacySettings = PrivacySettings()) =
        summarizeWeek(events, privacy, NOW, IST)

    @Test
    fun `no events gives an empty week with seven blank mood days`() {
        val result = summary(emptyList())

        assertThat(result.checkedInToday).isFalse()
        assertThat(result.talkCount).isEqualTo(0)
        assertThat(result.alerts).hasSize(0)
        assertThat(result.concerns!!).hasSize(0)
        assertThat(result.missedMedicationCount).isEqualTo(0)
        assertThat(result.moodTrend!!.map { it.mood }).isEqualTo(List(7) { null })
        assertThat(result.topConcern).isNull()
    }

    @Test
    fun `week days start at local midnight and end today`() {
        val starts = weekDayStarts(NOW, IST)

        assertThat(starts).hasSize(7)
        assertThat(starts.last()).isEqualTo(TODAY_START)
        assertThat(starts.first()).isEqualTo(TODAY_START - 6 * DAY)
    }

    @Test
    fun `check-in counts only events since midnight`() {
        assertThat(summary(listOf(event(TODAY_START + HOUR))).checkedInToday).isTrue()
        assertThat(summary(listOf(event(TODAY_START - 1))).checkedInToday).isFalse()
    }

    @Test
    fun `events older than seven days or in the future are ignored`() {
        val events = listOf(
            event(TODAY_START - 6 * DAY),
            event(TODAY_START - 6 * DAY - 1),
            event(NOW + HOUR)
        )

        assertThat(summary(events).talkCount).isEqualTo(1)
    }

    @Test
    fun `concerns are counted per event, sorted by count, without missed medication`() {
        val events = listOf(
            event(TODAY_START + 1, signals = listOf("pain", "pain")),
            event(TODAY_START + 2, signals = listOf("pain", "dizziness")),
            event(TODAY_START + 3, signals = listOf("missed_medication")),
            event(TODAY_START + 4, signals = listOf("missed_medication", "breathing")),
            event(TODAY_START + 5, signals = listOf("breathing"))
        )

        val result = summary(events)

        assertThat(result.concerns!!).containsExactly(
            SignalCount("breathing", 2),
            SignalCount("pain", 2),
            SignalCount("dizziness", 1)
        )
        assertThat(result.missedMedicationCount).isEqualTo(2)
        assertThat(result.topConcern).isEqualTo(SignalCount("breathing", 2))
    }

    @Test
    fun `mood per day is the most frequent one and a tie goes to the latest`() {
        val events = listOf(
            event(TODAY_START - DAY + HOUR, mood = Mood.LOW),
            event(TODAY_START - DAY + 2 * HOUR, mood = Mood.LOW),
            event(TODAY_START - DAY + 3 * HOUR, mood = Mood.HAPPY),
            event(TODAY_START + HOUR, mood = Mood.ANXIOUS),
            event(TODAY_START + 2 * HOUR, mood = Mood.CALM)
        )

        val moods = summary(events).moodTrend!!.map { it.mood }

        assertThat(moods).isEqualTo(listOf(null, null, null, null, null, Mood.LOW, Mood.CALM))
    }

    @Test
    fun `alerts are only acted-on events, newest first, capped at five`() {
        val events = (1..7).map {
            event(TODAY_START + it * HOUR, level = SafetyLevel.HIGH, action = EscalationAction.FAMILY_ALERT_SENT)
        } + event(TODAY_START + 10 * HOUR)

        val alerts = summary(events).alerts

        assertThat(alerts).hasSize(MAX_ALERTS)
        assertThat(alerts.map { it.timestampMillis }).isEqualTo((7 downTo 3).map { TODAY_START + it * HOUR })
        assertThat(alerts.first().snippet).isEqualTo("snippet")
    }

    @Test
    fun `privacy settings hide mood, health and snippets`() {
        val events = listOf(
            event(TODAY_START + HOUR, signals = listOf("pain", "missed_medication"), action = EscalationAction.LOGGED)
        )
        val privacy = PrivacySettings(allowMoodTrends = false, allowHealthConcernSummary = false, allowTranscriptSnippets = false)

        val result = summary(events, privacy)

        assertThat(result.moodTrend).isNull()
        assertThat(result.concerns).isNull()
        assertThat(result.missedMedicationCount).isNull()
        assertThat(result.topConcern).isNull()
        assertThat(result.alerts.single().snippet).isNull()
        assertThat(result.talkCount).isEqualTo(1)
        assertThat(result.privacy).isEqualTo(privacy)
    }

    @Test
    fun `blank snippet is not shown even when snippets are allowed`() {
        val result = summary(listOf(event(TODAY_START + HOUR, action = EscalationAction.LOGGED, snippet = " ")))

        assertThat(result.alerts.single().snippet).isNull()
    }
}
