package com.emm.mygame.ai.sentencefeedback.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class SentenceReadingTest {
    @Test
    fun `a sentence reads as its words in lower case and its marks`() {
        assertEquals(
            listOf("i", "study", "english", "on", "monday", "."),
            SentenceReading.of("I study English on Monday.").tokens,
        )
    }

    @Test
    fun `a sentence in lower case with a space before its period reads as the written one`() {
        assertEquals(
            listOf("i", "study", "english", "on", "monday", "."),
            SentenceReading.of("i study english on monday .").tokens,
        )
    }

    @Test
    fun `a sentence that ends in no mark is another sentence`() {
        val withoutPeriod: SentenceReading = SentenceReading.of("I study English on Monday")

        assertEquals(listOf("i", "study", "english", "on", "monday"), withoutPeriod.tokens)
        assertNotEquals(SentenceReading.of("I study English on Monday."), withoutPeriod)
    }

    @Test
    fun `a comma and a question mark are marks of their own`() {
        assertEquals(
            listOf("hello", ",", "how", "are", "you", "?"),
            SentenceReading.of("Hello , how are you ?").tokens,
        )
    }

    @Test
    fun `a mark with no space around it reads as the spaced one`() {
        assertEquals(listOf("hello", ",", "how", "are", "you", "?"), SentenceReading.of("Hello,how are you?").tokens)
    }

    @Test
    fun `an apostrophe parts a contraction into two words and a mark`() {
        assertEquals(listOf("i", "don", "'", "t", "know", "."), SentenceReading.of("I don't know.").tokens)
    }

    @Test
    fun `a typographic apostrophe reads as a straight one`() {
        assertEquals(listOf("i", "don", "'", "t", "know", "."), SentenceReading.of("I don’t know.").tokens)
    }

    @Test
    fun `typographic double quotes read as straight ones`() {
        assertEquals(
            listOf("she", "said", "\"", "no", "\"", "."),
            SentenceReading.of("She said “no”.").tokens,
        )
    }

    @Test
    fun `an accented letter is a letter and no mark`() {
        assertEquals(listOf("i", "like", "café", "."), SentenceReading.of("I like café.").tokens)
    }

    @Test
    fun `a line break is a space`() {
        assertEquals(listOf("i", "like", "coffee", "."), SentenceReading.of("I like\ncoffee.").tokens)
    }

    @Test
    fun `a hyphen and an apostrophe inside words are marks of their own`() {
        assertEquals(
            listOf("it", "'", "s", "a", "well", "-", "known", "fact", "!"),
            SentenceReading.of("It's a well-known fact!").tokens,
        )
    }
}
