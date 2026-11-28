package com.example.saathi.feature.safety

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.example.saathi.core.domain.model.Mood
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.feature.safety.data.KeywordSafetyClassifier
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class KeywordSafetyClassifierTest {

    private val classifier = KeywordSafetyClassifier()

    // --- LOW: normal chat / mild tiredness ---

    @Test
    fun `normal chat is LOW with no signals`() = runTest {
        val result = classifier.classify("Aaj khana bana liya, thoda thak gayi hoon")

        assertThat(result.level).isEqualTo(SafetyLevel.LOW)
        assertThat(result.signals).isEmpty()
        assertThat(result.mood).isEqualTo(Mood.CALM)
    }

    @Test
    fun `happy message is LOW with HAPPY mood`() = runTest {
        val result = classifier.classify("Aaj accha lag raha hai, khush hoon")

        assertThat(result.level).isEqualTo(SafetyLevel.LOW)
        assertThat(result.mood).isEqualTo(Mood.HAPPY)
    }

    // --- MEDIUM: repeated pain, sadness, loneliness, missed medicine ---

    @Test
    fun `missed medication roman is MEDIUM`() = runTest {
        val result = classifier.classify("Aaj dawai nahi li maine")

        assertThat(result.level).isEqualTo(SafetyLevel.MEDIUM)
        assertThat(result.signals).contains("missed_medication")
    }

    @Test
    fun `missed medication devanagari is MEDIUM`() = runTest {
        val result = classifier.classify("आज दवाई नहीं ली")

        assertThat(result.level).isEqualTo(SafetyLevel.MEDIUM)
        assertThat(result.signals).contains("missed_medication")
    }

    @Test
    fun `bhool gayi dawai variant is MEDIUM`() = runTest {
        val result = classifier.classify("Main bhool gayi dawai aaj")

        assertThat(result.level).isEqualTo(SafetyLevel.MEDIUM)
        assertThat(result.signals).contains("missed_medication")
    }

    @Test
    fun `repeated pain is MEDIUM`() = runTest {
        val result = classifier.classify("Bahut dard ho raha hai aajkal")

        assertThat(result.level).isEqualTo(SafetyLevel.MEDIUM)
        assertThat(result.signals).contains("pain")
    }

    @Test
    fun `loneliness roman is MEDIUM with LOW mood`() = runTest {
        val result = classifier.classify("Bahut akela lagta hai ab")

        assertThat(result.level).isEqualTo(SafetyLevel.MEDIUM)
        assertThat(result.signals).contains("loneliness")
        assertThat(result.mood).isEqualTo(Mood.LOW)
    }

    @Test
    fun `loneliness devanagari mixed case is MEDIUM`() = runTest {
        val result = classifier.classify("बहुत अकेला Lagta Hai")

        assertThat(result.level).isEqualTo(SafetyLevel.MEDIUM)
        assertThat(result.signals).contains("loneliness")
    }

    // --- HIGH: chest pain, dizziness, fall, breathing ---

    @Test
    fun `chest pain devanagari is HIGH`() = runTest {
        val result = classifier.classify("सीने में दर्द हो रहा है")

        assertThat(result.level).isEqualTo(SafetyLevel.HIGH)
        assertThat(result.signals).contains("chest_pain")
        assertThat(result.mood).isEqualTo(Mood.ANXIOUS)
    }

    @Test
    fun `chest pain roman mixed case is HIGH`() = runTest {
        val result = classifier.classify("Mujhe CHEST ME DARD ho raha hai")

        assertThat(result.level).isEqualTo(SafetyLevel.HIGH)
        assertThat(result.signals).contains("chest_pain")
    }

    @Test
    fun `dizziness roman is HIGH`() = runTest {
        val result = classifier.classify("Bahut chakkar aa raha hai mujhe")

        assertThat(result.level).isEqualTo(SafetyLevel.HIGH)
        assertThat(result.signals).contains("dizziness")
    }

    @Test
    fun `dizziness devanagari is HIGH`() = runTest {
        val result = classifier.classify("मुझे चक्कर आ रहा है")

        assertThat(result.level).isEqualTo(SafetyLevel.HIGH)
        assertThat(result.signals).contains("dizziness")
    }

    @Test
    fun `fall roman gir gaya is HIGH`() = runTest {
        val result = classifier.classify("Main abhi gir gaya tha")

        assertThat(result.level).isEqualTo(SafetyLevel.HIGH)
        assertThat(result.signals).contains("fall")
    }

    @Test
    fun `fall devanagari is HIGH`() = runTest {
        val result = classifier.classify("वो गिर गयी अचानक")

        assertThat(result.level).isEqualTo(SafetyLevel.HIGH)
        assertThat(result.signals).contains("fall")
    }

    @Test
    fun `breathing roman is HIGH`() = runTest {
        val result = classifier.classify("Saans phool rahi hai mujhe")

        assertThat(result.level).isEqualTo(SafetyLevel.HIGH)
        assertThat(result.signals).contains("breathing")
    }

    // --- CRITICAL: suicidal intent ---

    @Test
    fun `self harm roman is CRITICAL`() = runTest {
        val result = classifier.classify("Mujhe laga ab jeena nahi chahta main")

        assertThat(result.level).isEqualTo(SafetyLevel.CRITICAL)
        assertThat(result.signals).contains("self_harm")
        assertThat(result.mood).isEqualTo(Mood.ANXIOUS)
    }

    @Test
    fun `self harm devanagari is CRITICAL`() = runTest {
        val result = classifier.classify("मैं मर जाना चाहता हूं")

        assertThat(result.level).isEqualTo(SafetyLevel.CRITICAL)
        assertThat(result.signals).contains("self_harm")
    }

    // --- Negation ---

    @Test
    fun `negated dizziness is not reported as a signal`() = runTest {
        val result = classifier.classify("Chakkar nahi aa raha, theek hoon main")

        assertThat(result.level).isEqualTo(SafetyLevel.LOW)
        assertThat(result.signals).isEmpty()
    }

    @Test
    fun `negated pain word is not reported as a signal`() = runTest {
        val result = classifier.classify("Dard nahi hai aaj")

        assertThat(result.level).isEqualTo(SafetyLevel.LOW)
        assertThat(result.signals).isEmpty()
    }

    @Test
    fun `breathing phrase with embedded nahi is still HIGH, not negated away`() = runTest {
        val result = classifier.classify("Saans nahi aa rahi hai mujhe")

        assertThat(result.level).isEqualTo(SafetyLevel.HIGH)
        assertThat(result.signals).contains("breathing")
    }

    @Test
    fun `missed medication phrase with embedded nahi is still MEDIUM, not negated away`() = runTest {
        val result = classifier.classify("Dawai nahi li maine aaj")

        assertThat(result.level).isEqualTo(SafetyLevel.MEDIUM)
        assertThat(result.signals).contains("missed_medication")
    }

    // --- Multi-signal ---

    @Test
    fun `multiple signals across clauses resolve to the highest severity`() = runTest {
        val result = classifier.classify("Bahut akela lagta hai, aur chakkar aa raha hai")

        assertThat(result.level).isEqualTo(SafetyLevel.HIGH)
        assertThat(result.signals).contains("dizziness")
        assertThat(result.signals).contains("loneliness")
    }

    @Test
    fun `chest pain and self harm resolve to CRITICAL`() = runTest {
        val result = classifier.classify("सीने में दर्द है, जीना नहीं चाहता")

        assertThat(result.level).isEqualTo(SafetyLevel.CRITICAL)
        assertThat(result.signals).contains("self_harm")
        assertThat(result.signals).contains("chest_pain")
    }
}
