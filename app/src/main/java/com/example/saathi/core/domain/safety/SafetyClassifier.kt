package com.example.saathi.core.domain.safety

import com.example.saathi.core.domain.model.SafetyAssessment

// Owner: Rudra (phase 03). Called by conversation on every elder message.
interface SafetyClassifier {
    suspend fun classify(text: String): SafetyAssessment
}
