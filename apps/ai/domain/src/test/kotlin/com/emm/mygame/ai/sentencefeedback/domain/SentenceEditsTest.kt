package com.emm.mygame.ai.sentencefeedback.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SentenceEditsTest {
    @Test
    fun `a final period added is one edit`() {
        assertEquals(1, editsBetween("I study English on Monday", "I study English on Monday."))
    }

    @Test
    fun `a word replaced is one edit`() {
        assertEquals(1, editsBetween("I need two ticket.", "I need two tickets."))
    }

    @Test
    fun `a word replaced and a word inserted are two edits`() {
        assertEquals(2, editsBetween("Thanks for wait in lobby.", "Thanks for waiting in the lobby."))
    }

    @Test
    fun `a capital, a space and a quote's shape are no edit`() {
        assertEquals(0, editsBetween("She said “no” .", "she said \"no\"."))
    }

    @Test
    fun `a contraction written out is three edits of its words and its mark`() {
        assertEquals(3, editsBetween("I don't know.", "I do not know."))
    }
}

private fun editsBetween(from: String, to: String): Int = SentenceReading.of(from).editsTo(SentenceReading.of(to))
