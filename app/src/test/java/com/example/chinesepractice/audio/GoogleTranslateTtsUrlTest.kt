package com.example.chinesepractice.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleTranslateTtsUrlTest {

    @Test
    fun `builds Google Translate TTS URL for Mandarin Simplified`() {
        val url = GoogleTranslateTtsUrlBuilder.buildUrl("你好")

        assertTrue(url.startsWith("https://translate.google.com/translate_tts?"))
        assertTrue(url.contains("ie=UTF-8"))
        assertTrue(url.contains("tl=zh-CN"))
        assertTrue(url.contains("client=tw-ob"))
        assertEquals(
            "https://translate.google.com/translate_tts?ie=UTF-8&q=%E4%BD%A0%E5%A5%BD&tl=zh-CN&client=tw-ob",
            url,
        )
    }

    @Test
    fun `trims surrounding whitespace and encodes spaces as percent-20`() {
        val url = GoogleTranslateTtsUrlBuilder.buildUrl("  今天 天气 很好  ")

        assertTrue(url.contains("tl=zh-CN"))
        assertTrue(!url.contains("+"))
        assertTrue(url.contains("%20"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects blank text`() {
        GoogleTranslateTtsUrlBuilder.buildUrl("   ")
    }
}
