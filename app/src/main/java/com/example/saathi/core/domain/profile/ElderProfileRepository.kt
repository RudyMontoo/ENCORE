package com.example.saathi.core.domain.profile

import com.example.saathi.core.domain.model.ElderProfile
import com.example.saathi.core.domain.model.EmergencyContact
import com.example.saathi.core.domain.model.PrivacySettings
import kotlinx.coroutines.flow.Flow

// Owner: Atul Kumar Singh (phase 06). Escalation reads contacts, dashboard reads privacy.
interface ElderProfileRepository {
    fun observeProfile(): Flow<ElderProfile>
    suspend fun updatePrivacy(settings: PrivacySettings)
    suspend fun updateContacts(contacts: List<EmergencyContact>)
}
