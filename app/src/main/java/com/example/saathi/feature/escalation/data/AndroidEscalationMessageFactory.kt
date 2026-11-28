package com.example.saathi.feature.escalation.data

import android.content.Context
import com.example.saathi.R
import com.example.saathi.core.domain.model.ConversationEvent
import com.example.saathi.core.domain.model.ElderProfile
import com.example.saathi.core.domain.model.EmergencyContact
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.feature.escalation.domain.Alert
import com.example.saathi.feature.escalation.domain.EscalationMessageFactory
import java.text.DateFormat
import java.util.Date
import java.util.UUID

class AndroidEscalationMessageFactory(private val context: Context) : EscalationMessageFactory {
    override fun eventAlert(event: ConversationEvent, profile: ElderProfile, contact: EmergencyContact?): Alert {
        val critical = event.safety.level == SafetyLevel.CRITICAL
        val formattedTime = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(event.timestampMillis))
        val message = buildString {
            append(context.getString(R.string.escalation_detected, event.safety.reason.ifBlank {
                context.getString(R.string.escalation_unknown_concern)
            }))
            append('\n')
            append(context.getString(R.string.escalation_time, formattedTime))
            if (profile.privacy.allowTranscriptSnippets && event.transcriptSnippet.isNotBlank()) {
                append('\n')
                append(context.getString(R.string.escalation_snippet, event.transcriptSnippet))
            }
            append('\n')
            append(contact?.let { context.getString(R.string.escalation_contact_suggestion, it.name) }
                ?: context.getString(R.string.escalation_family_suggestion))
            if (critical) {
                append('\n')
                append(context.getString(R.string.escalation_emergency_guidance))
            }
        }
        return Alert(
            id = event.id,
            title = context.getString(if (critical) R.string.escalation_critical_title else R.string.escalation_family_title),
            message = message,
            contactName = contact?.name,
            contactPhone = contact?.phone?.takeIf(String::isNotBlank),
            emergencyGuidance = critical
        )
    }

    override fun checkInAlert(
        elderId: String,
        profile: ElderProfile,
        contact: EmergencyContact?,
        timestampMillis: Long
    ): Alert {
        val formattedTime = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(timestampMillis))
        val message = buildString {
            append(context.getString(R.string.escalation_check_in_message))
            append('\n')
            append(context.getString(R.string.escalation_time, formattedTime))
            contact?.let {
                append('\n')
                append(context.getString(R.string.escalation_contact_suggestion, it.name))
            }
        }
        return Alert(
            id = "check-in-$elderId-${UUID.randomUUID()}",
            title = context.getString(R.string.escalation_check_in_title, profile.name),
            message = message,
            contactName = contact?.name,
            contactPhone = contact?.phone?.takeIf(String::isNotBlank),
            lowUrgency = true
        )
    }
}
