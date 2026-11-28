package com.example.saathi.feature.escalation.domain

import com.example.saathi.core.domain.EmptyResult
import com.example.saathi.core.domain.Error

interface AlertNotifier {
    suspend fun send(alert: Alert): EmptyResult<AlertNotifierError>
}

interface EscalationMessageFactory {
    fun eventAlert(
        event: com.example.saathi.core.domain.model.ConversationEvent,
        profile: com.example.saathi.core.domain.model.ElderProfile,
        contact: com.example.saathi.core.domain.model.EmergencyContact?
    ): Alert

    fun checkInAlert(
        elderId: String,
        profile: com.example.saathi.core.domain.model.ElderProfile,
        contact: com.example.saathi.core.domain.model.EmergencyContact?,
        timestampMillis: Long
    ): Alert
}

sealed interface AlertNotifierError : Error {
    data object PermissionDenied : AlertNotifierError
    data object NotificationsDisabled : AlertNotifierError
    data object Unknown : AlertNotifierError
}
