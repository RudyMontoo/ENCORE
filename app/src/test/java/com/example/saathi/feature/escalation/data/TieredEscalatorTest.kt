package com.example.saathi.feature.escalation.data

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import com.example.saathi.core.domain.EmptyResult
import com.example.saathi.core.domain.Result
import com.example.saathi.core.domain.model.ConversationEvent
import com.example.saathi.core.domain.model.ElderProfile
import com.example.saathi.core.domain.model.EmergencyContact
import com.example.saathi.core.domain.model.EscalationAction
import com.example.saathi.core.domain.model.PrivacySettings
import com.example.saathi.core.domain.model.SafetyAssessment
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.core.domain.profile.ElderProfileRepository
import com.example.saathi.feature.escalation.domain.Alert
import com.example.saathi.feature.escalation.domain.AlertNotifier
import com.example.saathi.feature.escalation.domain.AlertNotifierError
import com.example.saathi.feature.escalation.domain.EscalationMessageFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class TieredEscalatorTest {
    private val profile = ElderProfile(
        elderId = "elder-1",
        name = "Kamla Devi",
        emergencyContacts = listOf(
            EmergencyContact("Rahul", "son", phone = "9876543210", priority = 2),
            EmergencyContact("Beta", "daughter", phone = "9123456780", priority = 1)
        )
    )

    @Test
    fun mapsEachSeverityAndSendsOnlyForHighAndCritical() = runTest {
        val cases = listOf(
            SafetyLevel.LOW to EscalationAction.NONE,
            SafetyLevel.MEDIUM to EscalationAction.LOGGED,
            SafetyLevel.HIGH to EscalationAction.FAMILY_ALERT_SENT,
            SafetyLevel.CRITICAL to EscalationAction.EMERGENCY_GUIDANCE_GIVEN
        )
        cases.forEach { (level, expected) ->
            val notifier = FakeNotifier()
            val result = TieredEscalator(notifier, FakeProfiles(profile), FakeMessages(), { NOW }).onEvent(event(level))
            assertThat(result).isEqualTo(expected)
            assertThat(notifier.alerts.size).isEqualTo(if (level == SafetyLevel.HIGH || level == SafetyLevel.CRITICAL) 1 else 0)
        }
    }

    @Test
    fun criticalAlertIncludes112Guidance() = runTest {
        val notifier = FakeNotifier()
        TieredEscalator(notifier, FakeProfiles(profile), FakeMessages(), { NOW }).onEvent(event(SafetyLevel.CRITICAL))
        assertThat(notifier.alerts.single().message).contains("112")
        assertThat(notifier.alerts.single().emergencyGuidance).isTrue()
    }

    @Test
    fun cooldownSuppressesDuplicatesAndAllowsAlertAfterWindow() = runTest {
        val notifier = FakeNotifier()
        var now = NOW
        val escalator = TieredEscalator(notifier, FakeProfiles(profile), FakeMessages(), { now })
        val high = event(SafetyLevel.HIGH)
        assertThat(escalator.onEvent(high)).isEqualTo(EscalationAction.FAMILY_ALERT_SENT)
        assertThat(escalator.onEvent(high.copy(id = "event-2"))).isEqualTo(EscalationAction.FAMILY_ALERT_SENT)
        assertThat(notifier.alerts.size).isEqualTo(1)
        now += 10 * 60 * 1000L + 1
        escalator.onEvent(high.copy(id = "event-3"))
        assertThat(notifier.alerts.size).isEqualTo(2)
    }

    @Test
    fun snippetIsIncludedOnlyWhenPrivacyAllowsIt() = runTest {
        val hiddenNotifier = FakeNotifier()
        val hiddenProfile = profile.copy(privacy = PrivacySettings(allowTranscriptSnippets = false))
        TieredEscalator(hiddenNotifier, FakeProfiles(hiddenProfile), FakeMessages(), { NOW }).onEvent(event(SafetyLevel.HIGH))
        assertThat(hiddenNotifier.alerts.single().message.contains("private words")).isFalse()

        val shownNotifier = FakeNotifier()
        val shownProfile = profile.copy(privacy = PrivacySettings(allowTranscriptSnippets = true))
        TieredEscalator(shownNotifier, FakeProfiles(shownProfile), FakeMessages(), { NOW }).onEvent(event(SafetyLevel.HIGH))
        assertThat(shownNotifier.alerts.single().message).contains("private words")
    }

    @Test
    fun choosesTheHighestPriorityContact() = runTest {
        val notifier = FakeNotifier()
        TieredEscalator(notifier, FakeProfiles(profile), FakeMessages(), { NOW }).onEvent(event(SafetyLevel.HIGH))
        val alert = notifier.alerts.single()
        assertThat(alert.contactName).isEqualTo("Beta")
        assertThat(alert.contactPhone).isEqualTo("9123456780")
        assertThat(alert.message).contains("Beta")
    }

    @Test
    fun noResponseSendsALowUrgencyCheckIn() = runTest {
        val notifier = FakeNotifier()
        TieredEscalator(notifier, FakeProfiles(profile), FakeMessages(), { NOW }).onNoResponse("elder-1")
        assertThat(notifier.alerts.single().title).contains("check-in")
        assertThat(notifier.alerts.single().message).contains("haal poochh lein")
        assertThat(notifier.alerts.single().lowUrgency).isTrue()
    }

    @Test
    fun notifierFailureDoesNotCrashConversationFlow() = runTest {
        val notifier = FakeNotifier().apply { result = Result.Error(AlertNotifierError.PermissionDenied) }
        val result = TieredEscalator(notifier, FakeProfiles(profile), FakeMessages(), { NOW }).onEvent(event(SafetyLevel.HIGH))
        assertThat(result).isEqualTo(EscalationAction.NONE)
        assertThat(notifier.alerts.size).isEqualTo(1)
    }

    private fun event(level: SafetyLevel) = ConversationEvent(
        id = "event-${level.name}",
        elderId = "elder-1",
        timestampMillis = NOW,
        transcriptSnippet = "private words",
        safety = SafetyAssessment(level, listOf("fall"), "Possible fall")
    )

    private class FakeNotifier : AlertNotifier {
        val alerts = mutableListOf<Alert>()
        var result: EmptyResult<AlertNotifierError> = Result.Success(Unit)

        override suspend fun send(alert: Alert): EmptyResult<AlertNotifierError> {
            alerts += alert
            return result
        }
    }

    private class FakeMessages : EscalationMessageFactory {
        override fun eventAlert(event: ConversationEvent, profile: ElderProfile, contact: EmergencyContact?): Alert {
            val critical = event.safety.level == SafetyLevel.CRITICAL
            val lines = mutableListOf(event.safety.reason, "Samay: $NOW")
            if (profile.privacy.allowTranscriptSnippets && event.transcriptSnippet.isNotBlank()) {
                lines += "Aapne kaha: ${event.transcriptSnippet}"
            }
            lines += contact?.let { "Kripya ${it.name} se sampark karein." } ?: "Kripya parivaar se sampark karein."
            if (critical) lines += "Zarurat ho toh 112 par call karein."
            return Alert(
                id = event.id,
                title = "Aashray family alert",
                message = lines.joinToString("\n"),
                contactName = contact?.name,
                contactPhone = contact?.phone,
                emergencyGuidance = critical
            )
        }

        override fun checkInAlert(
            elderId: String,
            profile: ElderProfile,
            contact: EmergencyContact?,
            timestampMillis: Long
        ) = Alert(
            id = "check-in-$elderId",
            title = "${profile.name} ke liye check-in",
            message = "Abhi awaaz nahi mili. Kripya haal poochh lein.",
            contactName = contact?.name,
            contactPhone = contact?.phone,
            lowUrgency = true
        )
    }

    private class FakeProfiles(private val profile: ElderProfile) : ElderProfileRepository {
        override fun observeProfile(): Flow<ElderProfile> = flowOf(profile)
        override suspend fun updatePrivacy(settings: PrivacySettings) = Unit
        override suspend fun updateContacts(contacts: List<EmergencyContact>) = Unit
    }

    private companion object {
        const val NOW = 1_795_952_400_000L
    }
}
