package com.example.saathi.feature.safety.data

import com.example.saathi.core.domain.model.Mood
import com.example.saathi.core.domain.model.SafetyAssessment
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.core.domain.safety.SafetyClassifier

// Offline-first rule-based classifier. See specs/office/03-safety-classifier.md for the phrase/severity table.
class KeywordSafetyClassifier : SafetyClassifier {

    override suspend fun classify(text: String): SafetyAssessment {
        val normalized = text.lowercase()
        val clauses = normalized.split(CLAUSE_DELIMITERS)

        val matchedSignals = linkedSetOf<String>()
        for (clause in clauses) {
            matchedSignals += matchPhrases(clause)
            matchedSignals += matchNegatableWords(clause)
        }

        if (matchedSignals.isEmpty()) {
            val mood = if (HAPPY_PHRASES.any { normalized.contains(it) }) Mood.HAPPY else Mood.CALM
            return SafetyAssessment(level = SafetyLevel.LOW, mood = mood)
        }

        val leadSignal = SIGNAL_PRIORITY.first { it in matchedSignals }
        return SafetyAssessment(
            level = SIGNAL_SEVERITY.getValue(leadSignal),
            signals = matchedSignals.toList(),
            reason = SIGNAL_REASON.getValue(leadSignal),
            mood = SIGNAL_MOOD.getValue(leadSignal)
        )
    }

    private fun matchPhrases(clause: String): List<String> =
        SIGNAL_PHRASES.filterValues { phrases -> phrases.any { clause.contains(it) } }.keys.toList()

    private fun matchNegatableWords(clause: String): List<String> {
        val hasNegation = NEGATION_WORDS.any { clause.contains(it) }
        if (hasNegation) return emptyList()
        return NEGATABLE_WORDS.filterKeys { word -> clause.contains(word) }.values.toList()
    }
}
