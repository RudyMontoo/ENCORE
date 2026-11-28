package com.example.saathi.feature.conversation.data

import com.example.saathi.core.domain.EmptyResult
import com.example.saathi.core.domain.Result
import com.example.saathi.feature.conversation.domain.SpeechSynthesisError
import com.example.saathi.feature.conversation.domain.SpeechSynthesizer

// Natural Sarvam Bulbul voice first; the phone's own Hindi voice if Bulbul fails, is slow, or has no key.
class SarvamSpeechSynthesizer(
    private val source: TtsAudioSource,
    private val player: AudioClipPlayer,
    private val fallback: SpeechSynthesizer,
    private val languageTag: String = "hi-IN",
    private val cacheSize: Int = 12
) : SpeechSynthesizer {

    // Saathi's own lines only (greeting, retries, emergency), kept in memory and never written to disk.
    private val cache = object : LinkedHashMap<String, List<ByteArray>>(cacheSize, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<ByteArray>>?) = size > cacheSize
    }

    override suspend fun speak(text: String): EmptyResult<SpeechSynthesisError> {
        val clips = cached(text) ?: when (val result = source.synthesize(text, languageTag)) {
            is Result.Success -> result.data
            is Result.Error -> return fallback.speak(text)
        }
        clips.forEachIndexed { index, clip ->
            // Only fall back if nothing has been heard yet, so the elder never hears a line twice.
            if (!player.play(clip)) return if (index == 0) fallback.speak(text) else Result.Success(Unit)
        }
        return Result.Success(Unit)
    }

    override suspend fun prefetch(lines: List<String>) {
        lines.distinct().filter { cached(it) == null }.forEach { line ->
            val result = source.synthesize(line, languageTag)
            if (result is Result.Success) synchronized(cache) { cache[line] = result.data }
        }
    }

    override fun stop() {
        player.stop()
        fallback.stop()
    }

    private fun cached(text: String): List<ByteArray>? = synchronized(cache) { cache[text] }
}
