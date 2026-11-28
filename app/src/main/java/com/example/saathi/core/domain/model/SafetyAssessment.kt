package com.example.saathi.core.domain.model

enum class SafetyLevel { LOW, MEDIUM, HIGH, CRITICAL }

enum class Mood { CALM, HAPPY, LOW, ANXIOUS, CONCERNED }

// signals are short tags like "dizziness", "fall", "chest_pain"; reason is one line for family.
data class SafetyAssessment(
    val level: SafetyLevel,
    val signals: List<String> = emptyList(),
    val reason: String = "",
    val mood: Mood = Mood.CALM
)
