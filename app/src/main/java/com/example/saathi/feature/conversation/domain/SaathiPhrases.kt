package com.example.saathi.feature.conversation.domain

import com.example.saathi.core.domain.model.SafetyLevel

// Fixed lines Saathi speaks without the AI, so safety moments never depend on the network.
interface SaathiPhrases {
    fun greeting(elderName: String): String
    fun retryPrompt(elderName: String, attempt: Int): String
    fun emergencyReply(elderName: String, level: SafetyLevel, contactName: String?): String
    fun fallbackReply(elderName: String): String
}
