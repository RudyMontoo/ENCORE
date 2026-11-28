package com.example.saathi.feature.privacy.data

import com.example.saathi.core.domain.model.ElderProfile
import com.example.saathi.core.domain.model.EmergencyContact
import com.example.saathi.core.domain.model.PrivacySettings
import com.example.saathi.core.domain.profile.ElderProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// shortcut: demo profile in memory, phase 06 moves it to DataStore.
class InMemoryElderProfileRepository : ElderProfileRepository {
    private val profile = MutableStateFlow(
        ElderProfile(
            elderId = DEMO_ELDER_ID,
            name = "Kamla Devi",
            dialectHint = "haryanvi",
            emergencyContacts = listOf(EmergencyContact(name = "Rahul", relation = "son", priority = 1)),
            trustedNeighbor = EmergencyContact(name = "Sharma Uncle", relation = "neighbor", priority = 2)
        )
    )

    override fun observeProfile() = profile.asStateFlow()

    override suspend fun updatePrivacy(settings: PrivacySettings) = profile.update { it.copy(privacy = settings) }

    override suspend fun updateContacts(contacts: List<EmergencyContact>) =
        profile.update { it.copy(emergencyContacts = contacts) }

    companion object {
        const val DEMO_ELDER_ID = "elder_001"
    }
}
