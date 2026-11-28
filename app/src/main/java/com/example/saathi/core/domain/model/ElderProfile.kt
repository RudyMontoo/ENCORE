package com.example.saathi.core.domain.model

data class EmergencyContact(
    val name: String,
    val relation: String,
    val telegramChatId: String = "",
    val phone: String = "",
    val priority: Int
)

data class PrivacySettings(
    val allowMoodTrends: Boolean = true,
    val allowHealthConcernSummary: Boolean = true,
    val allowTranscriptSnippets: Boolean = true,
    val storeRawAudio: Boolean = false
)

data class ElderProfile(
    val elderId: String,
    val name: String,
    val dialectHint: String = "hindi_hinglish",
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val trustedNeighbor: EmergencyContact? = null,
    val privacy: PrivacySettings = PrivacySettings()
)
