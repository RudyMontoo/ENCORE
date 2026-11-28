package com.example.saathi.feature.conversation.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.saathi.core.domain.EmptyResult
import com.example.saathi.core.domain.Result
import com.example.saathi.feature.conversation.domain.SpeechSynthesisError
import com.example.saathi.feature.conversation.domain.SpeechSynthesizer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

// Android TextToSpeech in Hindi, slightly slower than default so elders follow easily.
class AndroidSpeechSynthesizer(context: Context) : SpeechSynthesizer {

    private val initStatus = CompletableDeferred<Int>()
    private val tts = TextToSpeech(context.applicationContext) { status -> initStatus.complete(status) }
    private var hindiReady: Boolean? = null

    override suspend fun speak(text: String): EmptyResult<SpeechSynthesisError> {
        val status = withTimeoutOrNull(INIT_TIMEOUT_MILLIS) { initStatus.await() }
        if (status != TextToSpeech.SUCCESS) return Result.Error(SpeechSynthesisError.NOT_READY)
        if (!ensureHindi()) return Result.Error(SpeechSynthesisError.LANGUAGE_UNAVAILABLE)

        return suspendCancellableCoroutine { continuation ->
            val utteranceId = UUID.randomUUID().toString()
            fun finish(result: EmptyResult<SpeechSynthesisError>) {
                if (continuation.isActive) continuation.resume(result)
            }
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) { if (id == utteranceId) finish(Result.Success(Unit)) }
                override fun onStop(id: String?, interrupted: Boolean) { if (id == utteranceId) finish(Result.Success(Unit)) }
                override fun onError(id: String?, errorCode: Int) { if (id == utteranceId) finish(Result.Error(SpeechSynthesisError.FAILED)) }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) { if (id == utteranceId) finish(Result.Error(SpeechSynthesisError.FAILED)) }
            })
            continuation.invokeOnCancellation { tts.stop() }
            if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId) != TextToSpeech.SUCCESS) {
                finish(Result.Error(SpeechSynthesisError.FAILED))
            }
        }
    }

    override fun stop() {
        tts.stop()
    }

    private fun ensureHindi(): Boolean = hindiReady ?: run {
        val result = tts.setLanguage(Locale.forLanguageTag("hi-IN"))
        tts.setSpeechRate(0.9f)
        (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED).also { hindiReady = it }
    }

    private companion object {
        const val INIT_TIMEOUT_MILLIS = 5_000L
    }
}
