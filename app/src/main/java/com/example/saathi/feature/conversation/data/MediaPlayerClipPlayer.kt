package com.example.saathi.feature.conversation.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

interface AudioClipPlayer {
    // Returns true when the clip played to the end (or was stopped), false if it could not play.
    suspend fun play(clip: ByteArray): Boolean
    fun stop()
}

// Plays Saathi's own reply audio from a temp file that is deleted right after; elder audio never touches disk.
class MediaPlayerClipPlayer(private val context: Context) : AudioClipPlayer {

    private var player: MediaPlayer? = null
    private var pending: CancellableContinuation<Boolean>? = null

    override suspend fun play(clip: ByteArray): Boolean {
        val file = withContext(Dispatchers.IO) {
            File.createTempFile("saathi_reply", ".wav", context.cacheDir).apply { writeBytes(clip) }
        }
        try {
            return withContext(Dispatchers.Main) { playFile(file) }
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { file.delete() }
        }
    }

    private suspend fun playFile(file: File): Boolean = suspendCancellableCoroutine { continuation ->
        val mediaPlayer = MediaPlayer()
        player = mediaPlayer
        pending = continuation
        mediaPlayer.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        mediaPlayer.setOnCompletionListener { finish(it, played = true) }
        mediaPlayer.setOnErrorListener { mp, _, _ ->
            finish(mp, played = false)
            true
        }
        mediaPlayer.setOnPreparedListener { it.start() }
        continuation.invokeOnCancellation { release(mediaPlayer) }
        try {
            mediaPlayer.setDataSource(file.absolutePath)
            mediaPlayer.prepareAsync()
        } catch (e: Exception) {
            finish(mediaPlayer, played = false)
        }
    }

    // A manual stop counts as finished so the conversation moves on to listening.
    override fun stop() {
        player?.let { finish(it, played = true) }
    }

    private fun finish(mediaPlayer: MediaPlayer, played: Boolean) {
        val continuation = pending.takeIf { player === mediaPlayer }
        release(mediaPlayer)
        if (continuation?.isActive == true) continuation.resume(played)
    }

    private fun release(mediaPlayer: MediaPlayer) {
        runCatching { mediaPlayer.stop() }
        mediaPlayer.release()
        if (player === mediaPlayer) {
            player = null
            pending = null
        }
    }
}
