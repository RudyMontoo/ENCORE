package com.example.saathi.feature.safety.data

import com.example.saathi.core.domain.model.SafetyAssessment
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.core.domain.safety.SafetyClassifier

// shortcut: always LOW so others can run the app, Rudra replaces it in phase 03.
class StubSafetyClassifier : SafetyClassifier {
    override suspend fun classify(text: String) = SafetyAssessment(SafetyLevel.LOW)
}
