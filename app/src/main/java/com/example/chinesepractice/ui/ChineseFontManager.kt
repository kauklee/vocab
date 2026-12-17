package com.example.chinesepractice.ui

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import com.example.chinesepractice.model.ChineseFont
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Runtime load status of a [ChineseFont].
 */
sealed interface FontLoadStatus {
    data class Ready(val fontFamily: FontFamily) : FontLoadStatus
    data object Loading : FontLoadStatus
    data class Error(val message: String, val fallback: FontFamily) : FontLoadStatus
}

/**
 * Downloads, caches, and loads Simplified Chinese fonts on demand so the app
 * stays lightweight while supporting 5 popular Chinese typefaces plus Default.
 */
class ChineseFontManager(context: Context) {

    private val fontsDir = File(context.applicationContext.filesDir, "chinese_fonts").apply {
        mkdirs()
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val fontMutexes = ChineseFont.entries.associateWith { Mutex() }

    private val _fontStates = MutableStateFlow<Map<ChineseFont, FontLoadStatus>>(
        mapOf(ChineseFont.DEFAULT to FontLoadStatus.Ready(FontFamily.Default))
    )
    val fontStates: StateFlow<Map<ChineseFont, FontLoadStatus>> = _fontStates.asStateFlow()

    init {
        scope.launch {
            loadCachedFonts()
        }
    }

    fun ensureFontLoaded(font: ChineseFont) {
        if (font == ChineseFont.DEFAULT) return
        val current = _fontStates.value[font]
        if (current is FontLoadStatus.Ready || current is FontLoadStatus.Loading) return

        scope.launch {
            loadOrDownloadFont(font)
        }
    }

    fun resolveFontFamily(font: ChineseFont, states: Map<ChineseFont, FontLoadStatus>): FontFamily {
        return when (val status = states[font]) {
            is FontLoadStatus.Ready -> status.fontFamily
            is FontLoadStatus.Error -> status.fallback
            FontLoadStatus.Loading, null -> fallbackFamilyFor(font)
        }
    }

    fun release() {
        scope.cancel()
    }

    private suspend fun loadCachedFonts() {
        withContext(Dispatchers.IO) {
            ChineseFont.entries.forEach { font ->
                val cacheFile = cacheFileFor(font) ?: return@forEach
                if (cacheFile.exists() && cacheFile.length() > 0L) {
                    val family = tryLoadFontFamily(cacheFile)
                    if (family != null) {
                        _fontStates.update { it + (font to FontLoadStatus.Ready(family)) }
                    } else {
                        cacheFile.delete()
                    }
                }
            }
        }
    }

    private suspend fun loadOrDownloadFont(font: ChineseFont) {
        val mutex = fontMutexes[font] ?: return
        mutex.withLock {
            if (_fontStates.value[font] is FontLoadStatus.Ready) return

            val cacheFile = cacheFileFor(font)
            val downloadUrl = font.downloadUrl
            if (cacheFile == null || downloadUrl == null) {
                _fontStates.update { it + (font to FontLoadStatus.Ready(FontFamily.Default)) }
                return
            }

            _fontStates.update { it + (font to FontLoadStatus.Loading) }

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    if (cacheFile.exists() && cacheFile.length() > 0L) {
                        tryLoadFontFamily(cacheFile)?.let { return@runCatching it }
                        cacheFile.delete()
                    }
                    downloadToFile(downloadUrl, cacheFile)
                    tryLoadFontFamily(cacheFile)
                        ?: run {
                            cacheFile.delete()
                            throw IOException("Downloaded font file could not be parsed.")
                        }
                }
            }

            result.onSuccess { family ->
                _fontStates.update { it + (font to FontLoadStatus.Ready(family)) }
            }.onFailure { error ->
                _fontStates.update {
                    it + (
                        font to FontLoadStatus.Error(
                            message = error.message ?: "Unable to download ${font.displayName}.",
                            fallback = fallbackFamilyFor(font),
                        )
                        )
                }
            }
        }
    }

    private fun downloadToFile(urlString: String, targetFile: File) {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "ChinesePracticeAndroid/1.0")
        }

        try {
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                throw IOException("Font download failed (HTTP $statusCode).")
            }

            val tempFile = File(fontsDir, "${targetFile.name}.tmp")
            connection.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            if (tempFile.length() == 0L) {
                tempFile.delete()
                throw IOException("Downloaded font file was empty.")
            }

            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun tryLoadFontFamily(file: File): FontFamily? {
        return runCatching {
            val typeface = Typeface.createFromFile(file)
            FontFamily(typeface)
        }.getOrNull()
    }

    private fun cacheFileFor(font: ChineseFont): File? {
        val name = font.cacheFileName ?: return null
        return File(fontsDir, name)
    }

    private fun fallbackFamilyFor(font: ChineseFont): FontFamily {
        return when (font) {
            ChineseFont.DEFAULT -> FontFamily.Default
            ChineseFont.NOTO_SANS_SC,
            ChineseFont.ZCOOL_KUAILE,
            -> FontFamily.SansSerif
            ChineseFont.NOTO_SERIF_SC,
            ChineseFont.ZCOOL_XIAOWEI,
            -> FontFamily.Serif
            ChineseFont.MA_SHAN_ZHENG -> FontFamily.Cursive
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
    }
}
