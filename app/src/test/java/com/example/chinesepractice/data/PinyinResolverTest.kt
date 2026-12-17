package com.example.chinesepractice.data

import com.example.chinesepractice.model.StudyItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PinyinResolverTest {

    @Test
    fun `prefers explicit pinyin from imported file over transliterator`() {
        val item = StudyItem(text = "学习", pinyin = "xué xí", meaning = "to study")
        val resolved = PinyinResolver.resolve(item) { "ignored" }

        assertEquals("xué xí", resolved)
    }

    @Test
    fun `falls back to transliterator when file only has chinese and meaning`() {
        val item = StudyItem(text = "你好", meaning = "hello")
        val resolved = PinyinResolver.resolve(item) { "  nǐ   hǎo  " }

        assertEquals("nǐ hǎo", resolved)
    }

    @Test
    fun `returns null gracefully when no pinyin and transliterator unavailable`() {
        val item = StudyItem(text = "你好", meaning = "hello")
        val resolved = PinyinResolver.resolve(item) { null }

        assertNull(resolved)
    }
}
