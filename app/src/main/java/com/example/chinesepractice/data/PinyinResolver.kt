package com.example.chinesepractice.data

import android.icu.text.Transliterator
import com.example.chinesepractice.model.StudyItem

/**
 * Resolves PinYin for a [StudyItem].
 *
 * Returns the explicit PinYin from the imported file if provided, and otherwise
 * converts the Simplified Chinese text using Android's built-in ICU `Han-Latin`
 * transliterator (available on API 24+).
 */
object PinyinResolver {

    private val hanLatinTransliterator: Transliterator? by lazy {
        runCatching { Transliterator.getInstance("Han-Latin") }.getOrNull()
    }

    fun resolve(
        item: StudyItem,
        transliterate: (String) -> String? = ::defaultTransliterate,
    ): String? {
        item.pinyin?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }

        val text = item.text.trim()
        if (text.isEmpty()) return null

        return transliterate(text)
            ?.trim()
            ?.replace(Regex("\\s+"), " ")
            ?.takeIf { it.isNotEmpty() }
    }

    private fun defaultTransliterate(text: String): String? {
        return runCatching { hanLatinTransliterator?.transliterate(text) }.getOrNull()
    }
}
