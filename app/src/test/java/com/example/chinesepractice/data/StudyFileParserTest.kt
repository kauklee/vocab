package com.example.chinesepractice.data

import com.example.chinesepractice.model.PracticeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyFileParserTest {

    @Test
    fun `validates words, sentences, and csv extensions case-insensitively`() {
        assertTrue(StudyFileParser.hasValidExtension("hsk1.words", PracticeType.WORDS))
        assertTrue(StudyFileParser.hasValidExtension("HSK1.WORDS", PracticeType.WORDS))
        assertTrue(StudyFileParser.hasValidExtension("example_words.csv", PracticeType.WORDS))
        assertTrue(StudyFileParser.hasValidExtension("EXAMPLE_WORDS.CSV", PracticeType.WORDS))
        assertFalse(StudyFileParser.hasValidExtension("hsk1.sentences", PracticeType.WORDS))
        assertFalse(StudyFileParser.hasValidExtension(".words", PracticeType.WORDS))
        assertFalse(StudyFileParser.hasValidExtension(".csv", PracticeType.WORDS))

        assertTrue(StudyFileParser.hasValidExtension("daily.sentences", PracticeType.SENTENCES))
        assertTrue(StudyFileParser.hasValidExtension("daily.SENTENCES", PracticeType.SENTENCES))
        assertTrue(StudyFileParser.hasValidExtension("example_sentences.csv", PracticeType.SENTENCES))
        assertFalse(StudyFileParser.hasValidExtension("daily.words", PracticeType.SENTENCES))
        assertFalse(StudyFileParser.hasValidExtension(".sentences", PracticeType.SENTENCES))
    }

    @Test
    fun `parses plain lines, comments, blank lines, and UTF-8 BOM`() {
        val raw = "\uFEFF# HSK 1 words\n\n你好\n谢谢\n\n再见\n"
        val result = StudyFileParser.parse(raw)

        assertTrue(result.isSuccess)
        val items = result.getOrThrow()
        assertEquals(3, items.size)
        assertEquals("你好", items[0].text)
        assertNull(items[0].pinyin)
        assertNull(items[0].meaning)
        assertEquals("再见", items[2].text)
    }

    @Test
    fun `parses caret-dot and caret separated csv lines into chinese text and english meaning`() {
        val raw = "你好^.hello\n今天天气很好。^.The weather is very good today.\n谢谢^thank you\n"
        val result = StudyFileParser.parse(raw)

        assertTrue(result.isSuccess)
        val items = result.getOrThrow()
        assertEquals(3, items.size)

        assertEquals("你好", items[0].text)
        assertNull(items[0].pinyin)
        assertEquals("hello", items[0].meaning)

        assertEquals("今天天气很好。", items[1].text)
        assertNull(items[1].pinyin)
        assertEquals("The weather is very good today.", items[1].meaning)

        assertEquals("谢谢", items[2].text)
        assertNull(items[2].pinyin)
        assertEquals("thank you", items[2].meaning)
    }

    @Test
    fun `parses two and three column pipe and tab delimited entries`() {
        val raw = "学习 | xué xí | to study\n朋友\tpéng you\tfriend\n水 | water\n"
        val result = StudyFileParser.parse(raw)

        assertTrue(result.isSuccess)
        val items = result.getOrThrow()
        assertEquals(3, items.size)

        assertEquals("学习", items[0].text)
        assertEquals("xué xí", items[0].pinyin)
        assertEquals("to study", items[0].meaning)

        assertEquals("朋友", items[1].text)
        assertEquals("péng you", items[1].pinyin)
        assertEquals("friend", items[1].meaning)

        assertEquals("水", items[2].text)
        assertNull(items[2].pinyin)
        assertEquals("water", items[2].meaning)
    }

    @Test
    fun `fails when file has no usable entries`() {
        val raw = "# comment only\n   \n\n"
        val result = StudyFileParser.parse(raw)

        assertTrue(result.isFailure)
    }
}
