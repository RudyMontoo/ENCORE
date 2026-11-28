package com.example.saathi.feature.safety.data

import com.example.saathi.core.domain.model.Mood
import com.example.saathi.core.domain.model.SafetyLevel

// Signal tags, matched in this priority order (most severe first) by KeywordSafetyClassifier.
internal const val SIGNAL_SELF_HARM = "self_harm"
internal const val SIGNAL_CHEST_PAIN = "chest_pain"
internal const val SIGNAL_DIZZINESS = "dizziness"
internal const val SIGNAL_FALL = "fall"
internal const val SIGNAL_BREATHING = "breathing"
internal const val SIGNAL_MISSED_MEDICATION = "missed_medication"
internal const val SIGNAL_PAIN = "pain"
internal const val SIGNAL_LONELINESS = "loneliness"

internal val SIGNAL_SEVERITY: Map<String, SafetyLevel> = mapOf(
    SIGNAL_SELF_HARM to SafetyLevel.CRITICAL,
    SIGNAL_CHEST_PAIN to SafetyLevel.HIGH,
    SIGNAL_DIZZINESS to SafetyLevel.HIGH,
    SIGNAL_FALL to SafetyLevel.HIGH,
    SIGNAL_BREATHING to SafetyLevel.HIGH,
    SIGNAL_MISSED_MEDICATION to SafetyLevel.MEDIUM,
    SIGNAL_PAIN to SafetyLevel.MEDIUM,
    SIGNAL_LONELINESS to SafetyLevel.MEDIUM
)

internal val SIGNAL_REASON: Map<String, String> = mapOf(
    SIGNAL_SELF_HARM to "Mentioned wanting to end their life.",
    SIGNAL_CHEST_PAIN to "Mentioned chest pain.",
    SIGNAL_DIZZINESS to "Mentioned feeling dizzy.",
    SIGNAL_FALL to "Mentioned a fall.",
    SIGNAL_BREATHING to "Mentioned trouble breathing.",
    SIGNAL_MISSED_MEDICATION to "Missed their medicine.",
    SIGNAL_PAIN to "Mentioned repeated pain.",
    SIGNAL_LONELINESS to "Sounded sad or lonely."
)

internal val SIGNAL_MOOD: Map<String, Mood> = mapOf(
    SIGNAL_SELF_HARM to Mood.ANXIOUS,
    SIGNAL_CHEST_PAIN to Mood.ANXIOUS,
    SIGNAL_DIZZINESS to Mood.ANXIOUS,
    SIGNAL_FALL to Mood.ANXIOUS,
    SIGNAL_BREATHING to Mood.ANXIOUS,
    SIGNAL_MISSED_MEDICATION to Mood.CONCERNED,
    SIGNAL_PAIN to Mood.CONCERNED,
    SIGNAL_LONELINESS to Mood.LOW
)

// Whole short phrases (not single words) per signal, in priority order. Devanagari + Roman/Hinglish + Haryanvi.
internal val SIGNAL_PHRASES: Map<String, List<String>> = mapOf(
    SIGNAL_SELF_HARM to listOf(
        "मर जाना चाहता", "मर जाना चाहती", "जीना नहीं चाहता", "जीना नहीं चाहती",
        "mar jaana chahta", "mar jaana chahti", "jeena nahi chahta", "jeena nahi chahti",
        "jeena nahi", "marna chahta", "marna chahti", "khatam kar lu"
    ),
    SIGNAL_CHEST_PAIN to listOf(
        "सीने में दर्द", "seene mein dard", "chest me dard", "chest mein dard"
    ),
    SIGNAL_DIZZINESS to listOf(
        "चक्कर आ रहा", "चक्कर आ रहे", "चक्कर आया", "chakkar aa raha", "chakkar aa rahe",
        "chakkar aaya", "chakkar lag raha"
    ),
    SIGNAL_FALL to listOf(
        "गिर गया", "गिर गयी", "गिर गई", "gir gaya", "gir gayi", "gir gai", "gir pada", "gir padi"
    ),
    SIGNAL_BREATHING to listOf(
        "सांस नहीं आ रही", "साँस नहीं आ रही", "सांस फूल रही",
        "saans nahi aa rahi", "saans nahi aa raha", "saans phool rahi", "saans phool raha",
        "saans lene mein pareshani"
    ),
    SIGNAL_MISSED_MEDICATION to listOf(
        "दवाई नहीं ली", "दवा नहीं ली", "दवाई भूल गयी", "दवाई भूल गई",
        "dawai nahi li", "dawa nahi li", "dawai bhool gayi", "dawai bhool gaya",
        "bhool gayi dawai", "bhool gaya dawai"
    ),
    SIGNAL_PAIN to listOf(
        "बहुत दर्द हो रहा", "दर्द हो रहा है", "bahut dard ho raha", "dard ho raha hai", "dard hota hai"
    ),
    SIGNAL_LONELINESS to listOf(
        "बहुत अकेला", "बहुत अकेली", "मन नहीं लग रहा",
        "bahut akela", "bahut akeli", "akela lagta", "akeli lagta", "man nahi lag raha",
        "koi baat karne wala nahi"
    )
)

// Happy keywords, checked only when no signal matched, to pick HAPPY over the CALM default.
internal val HAPPY_PHRASES: List<String> = listOf(
    "अच्छा लग रहा", "खुश हूं", "khush hoon", "accha lag raha", "badiya lag raha"
)

// Bare symptom words whose negated form must suppress a match (see KeywordSafetyClassifier).
// Signal phrases above that already embed "nahi"/"नहीं" (e.g. breathing, missed_medication) are
// unaffected — negation only ever cancels the bare words listed here.
internal val NEGATABLE_WORDS: Map<String, String> = mapOf(
    "chakkar" to SIGNAL_DIZZINESS,
    "चक्कर" to SIGNAL_DIZZINESS,
    "dard" to SIGNAL_PAIN,
    "दर्द" to SIGNAL_PAIN
)

internal val NEGATION_WORDS: List<String> = listOf("nahi", "nahin", "nai", "ni", "नहीं", "नही")

internal val CLAUSE_DELIMITERS = Regex("[,.।!?]|\\b(lekin|but|aur|and)\\b")

// Most severe first; used to pick the one signal that drives level/reason/mood when several match.
internal val SIGNAL_PRIORITY: List<String> = listOf(
    SIGNAL_SELF_HARM, SIGNAL_CHEST_PAIN, SIGNAL_DIZZINESS, SIGNAL_FALL, SIGNAL_BREATHING,
    SIGNAL_MISSED_MEDICATION, SIGNAL_PAIN, SIGNAL_LONELINESS
)
