package com.example.saathi.feature.escalation.domain

data class Alert(
    val id: String,
    val title: String,
    val message: String,
    val contactName: String? = null,
    val contactPhone: String? = null,
    val emergencyGuidance: Boolean = false,
    val lowUrgency: Boolean = false
)
