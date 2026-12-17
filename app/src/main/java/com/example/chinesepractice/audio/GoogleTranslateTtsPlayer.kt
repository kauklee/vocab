package com.example.chinesepractice.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.chinesepractice.model.PlaybackState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

/**
 * Builds Google Translate TTS URLs for Mandarin Simplified Chinese (`zh-CN`).
 */
object GoogleTranslateTtsUrlBuilder {
    private const val BASE_URL = "https://translate.google.com/translate_tts"
    private const val LANGUAGE_MANDARIN_SIMPLIFIED = "zh-CN"

    fun buildUrl(text: String): String {
        val trimmed = text.trim()
        require(trimmed.isNotEmpty()) { "Text to pronounce must not be blank." }
        val encodedText = URLEncoder.encode(trimmed, Charsets.UTF_8.name()).replace("+", "%20")
        return "$BASE_URL?ie=UTF-8&q=$encodedText&tl=$LANGUAGE_MANDARIN_SIMPLIFIED&client=tw-ob"
    }
}

/**
 * Fetches Mandarin Simplified pronunciation audio from the Google Translate TTS URL,
 * caches MP3 clips locally, and plays them using [MediaPlayer].
 */
class GoogleTranslateTtsPlayer(context: Context) {

    private val cacheDir = File(context.applicationContext.cacheDir, "tts_cache").apply {
        mkdirs()
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private var activeJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null

    fun pronounce(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        stopPlaybackOnly()
        activeJob?.cancel()

        activeJob = scope.launch {
            _playbackState.value = PlaybackState.Loading
            val audioFile = withContext(Dispatchers.IO) {
                runCatching { fetchOrGetCachedAudio(trimmed) }
            }

            audioFile.onSuccess { file ->
                startMediaPlayer(file)
            }.onFailure { error ->
                _playbackState.value = PlaybackState.Error(
                    error.message ?: "Unable to fetch pronunciation audio."
                )
            }
        }
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        stopPlaybackOnly()
        _playbackState.value = PlaybackState.Idle
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun fetchOrGetCachedAudio(text: String): File {
        val targetFile = File(cacheDir, "${sha256(text)}.mp3")
        if (targetFile.exists() && targetFile.length() > 0L) {
            return targetFile
        }

        val ttsUrl = GoogleTranslateTtsUrlBuilder.buildUrl(text)
        val connection = (URL(ttsUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Referer", "https://translate.google.com/")
        }

        try {
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                throw IOException("Google Translate TTS returned HTTP $statusCode.")
            }

            val bytes = connection.inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) {
                throw IOException("Google Translate TTS returned empty audio.")
            }

            val tempFile = File(cacheDir, "${targetFile.name}.tmp")
            tempFile.writeBytes(bytes)
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            return targetFile
        } finally {
            connection.disconnect()
        }
    }

    private fun startMediaPlayer(file: File) {
        stopPlaybackOnly()

        val player = MediaPlayer()
        mediaPlayer = player

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            player.setDataSource(file.absolutePath)
            player.setOnPreparedListener { prepared ->
                _playbackState.value = PlaybackState.Playing
                prepared.start()
            }
            player.setOnCompletionListener {
                stopPlaybackOnly()
                _playbackState.value = PlaybackState.Idle
            }
            player.setOnErrorListener { _, what, extra ->
                stopPlaybackOnly()
                _playbackState.value = PlaybackState.Error(
                    "Audio playback failed (code $what/$extra)."
                )
                true
            }
            player.prepareAsync()
        } catch (e: Exception) {
            stopPlaybackOnly()
            _playbackState.value = PlaybackState.Error(
                e.message ?: "Unable to play pronunciation audio."
            )
        }
    }

    private fun stopPlaybackOnly() {
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) {
                    player.stop()
                }
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
        mediaPlayer = null
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 10_000
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    }
}
