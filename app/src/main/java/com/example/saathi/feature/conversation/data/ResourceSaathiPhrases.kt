package com.example.saathi.feature.conversation.data

import android.content.Context
import com.example.saathi.R
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.feature.conversation.domain.SaathiPhrases

// Spoken lines live in strings_conversation.xml so they can be reviewed and edited without code changes.
class ResourceSaathiPhrases(private val context: Context) : SaathiPhrases {

    override fun greeting(elderName: String) = context.getString(R.string.phrase_greeting, address(elderName))

    override fun retryPrompt(elderName: String, attempt: Int) = context.getString(
        if (attempt <= 1) R.string.phrase_retry_first else R.string.phrase_retry_second,
        address(elderName)
    )

    override fun emergencyReply(elderName: String, level: SafetyLevel, contactName: String?): String {
        val who = contactName?.takeIf { it.isNotBlank() } ?: context.getString(R.string.phrase_your_family)
        val id = if (level == SafetyLevel.CRITICAL) R.string.phrase_emergency_critical else R.string.phrase_emergency_high
        return context.getString(id, address(elderName), who)
    }

    override fun fallbackReply(elderName: String) = context.getString(R.string.phrase_fallback, address(elderName))

    // "Kamla Devi" becomes "Kamla जी", the respectful way Saathi addresses the elder.
    private fun address(elderName: String): String {
        val firstName = elderName.trim().substringBefore(' ')
        return if (firstName.isBlank()) context.getString(R.string.phrase_default_address) else "$firstName जी"
    }
}
