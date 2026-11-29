package com.example.saathi.feature.dashboard.data

import com.example.saathi.core.domain.event.ConversationEventRepository
import com.example.saathi.core.domain.model.ConversationEvent
import com.example.saathi.core.domain.model.EscalationAction
import com.example.saathi.core.domain.model.Mood
import com.example.saathi.core.domain.model.SafetyAssessment
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.feature.dashboard.domain.DemoWeekSeeder
import com.example.saathi.feature.dashboard.domain.WEEK_DAYS
import com.example.saathi.feature.dashboard.domain.weekDayStarts
import java.util.TimeZone

private const val HOUR_MILLIS = 60 * 60 * 1000L
private const val MINUTE_MILLIS = 60 * 1000L

private data class DemoLine(
    val daysAgo: Int,
    val hour: Int,
    val snippet: String,
    val safety: SafetyAssessment,
    val action: EscalationAction = EscalationAction.NONE
)

private fun calm(mood: Mood = Mood.CALM) = SafetyAssessment(SafetyLevel.LOW, mood = mood)

private val PAIN = SafetyAssessment(SafetyLevel.MEDIUM, listOf("pain"), "Mentioned repeated pain.", Mood.LOW)
private val MISSED_MEDICINE = SafetyAssessment(SafetyLevel.MEDIUM, listOf("missed_medication"), "Missed their medicine.", Mood.ANXIOUS)

// 15 lines: knee pain 4 times, medicine missed twice, one lonely day and one HIGH dizziness alert.
private val DEMO_WEEK = listOf(
    DemoLine(6, 8, "Aaj subah mandir gayi thi", calm()),
    DemoLine(6, 19, "Rahul ka phone aaya tha, bahut accha laga", calm(Mood.HAPPY)),
    DemoLine(5, 9, "Ghutne mein dard ho raha hai", PAIN),
    DemoLine(5, 13, "Khana kha liya, dal chawal banaye the", calm()),
    DemoLine(4, 9, "Subah ki dawai bhool gayi", MISSED_MEDICINE, EscalationAction.LOGGED),
    DemoLine(4, 18, "Seedhi chadhte waqt ghutna dukhta hai", PAIN),
    DemoLine(3, 11, "Aaj bahut akela lag raha hai", SafetyAssessment(SafetyLevel.MEDIUM, listOf("loneliness"), "Sounded sad or lonely.", Mood.LOW), EscalationAction.CHECK_IN_ALERT_SENT),
    DemoLine(3, 20, "TV pe bhajan sune", calm()),
    DemoLine(2, 10, "Ghutne ka dard aaj bhi hai", PAIN),
    DemoLine(2, 17, "Padosan chai pe aayi thi", calm(Mood.HAPPY)),
    DemoLine(1, 8, "Thoda chakkar aa raha hai, baith gayi hoon", SafetyAssessment(SafetyLevel.HIGH, listOf("dizziness"), "Mentioned feeling dizzy.", Mood.ANXIOUS), EscalationAction.FAMILY_ALERT_SENT),
    DemoLine(1, 14, "Raat ki dawai nahi li thi", MISSED_MEDICINE, EscalationAction.LOGGED),
    DemoLine(1, 21, "Ghutne pe tel lagaya", PAIN),
    DemoLine(0, 8, "Ab theek lag raha hai, chakkar nahi hai", calm()),
    DemoLine(0, 9, "Aaj Rahul aane wala hai", calm(Mood.HAPPY))
)

class RepositoryDemoWeekSeeder(
    private val eventRepository: ConversationEventRepository,
    private val timeZone: TimeZone = TimeZone.getDefault()
) : DemoWeekSeeder {

    override suspend fun seed(elderId: String, nowMillis: Long) {
        val dayStarts = weekDayStarts(nowMillis, timeZone)
        DEMO_WEEK.forEachIndexed { index, line ->
            val planned = dayStarts[WEEK_DAYS - 1 - line.daysAgo] + line.hour * HOUR_MILLIS + index * MINUTE_MILLIS
            eventRepository.save(
                ConversationEvent(
                    id = "demo_${nowMillis}_$index",
                    elderId = elderId,
                    timestampMillis = minOf(planned, nowMillis - (DEMO_WEEK.size - index) * MINUTE_MILLIS), // today's lines never land in the future
                    transcriptSnippet = line.snippet,
                    safety = line.safety,
                    actionTaken = line.action
                )
            )
        }
    }
}
