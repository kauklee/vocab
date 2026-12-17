package com.example.chinesepractice.model

import com.example.chinesepractice.ui.DeckSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PracticeSequenceAndSessionTest {

    @Test
    fun `file order keeps exact sequential indices`() {
        val sequence = buildPracticeSequence(itemCount = 5, orderMode = OrderMode.FILE_ORDER)
        assertEquals(listOf(0, 1, 2, 3, 4), sequence)
    }

    @Test
    fun `random order contains every index exactly once`() {
        val sequence = buildPracticeSequence(
            itemCount = 10,
            orderMode = OrderMode.RANDOM,
            random = Random(seed = 42),
        )
        assertEquals(10, sequence.size)
        assertEquals((0 until 10).toSet(), sequence.toSet())
    }

    @Test
    fun `deck session navigation respects boundaries in random order`() {
        val items = listOf(
            StudyItem("一"),
            StudyItem("二"),
            StudyItem("三"),
        )
        val deck = ImportedDeck("test.words", items)
        val sequence = listOf(2, 0, 1)

        val first = DeckSession(deck = deck, sequence = sequence, currentPosition = 0)
        assertEquals("三", first.currentItem?.text)
        assertFalse(first.canGoPrevious)
        assertTrue(first.canGoNext)

        val second = first.copy(currentPosition = 1)
        assertEquals("一", second.currentItem?.text)
        assertTrue(second.canGoPrevious)
        assertTrue(second.canGoNext)

        val last = first.copy(currentPosition = 2)
        assertEquals("二", last.currentItem?.text)
        assertTrue(last.canGoPrevious)
        assertFalse(last.canGoNext)
    }

    @Test
    fun `chinese font catalog includes default plus five Chinese fonts`() {
        val fonts = ChineseFont.entries
        assertEquals(6, fonts.size)
        assertEquals(ChineseFont.DEFAULT, fonts.first())
        assertNull(ChineseFont.DEFAULT.downloadUrl)
        assertNull(ChineseFont.DEFAULT.cacheFileName)

        val customFonts = fonts.drop(1)
        assertEquals(5, customFonts.size)
        customFonts.forEach { font ->
            assertNotNull(font.downloadUrl)
            assertTrue(font.downloadUrl!!.startsWith("https://"))
            assertNotNull(font.cacheFileName)
            assertTrue(font.cacheFileName!!.endsWith(".ttf"))
        }
        assertEquals(5, customFonts.map { it.cacheFileName }.toSet().size)
    }
}
