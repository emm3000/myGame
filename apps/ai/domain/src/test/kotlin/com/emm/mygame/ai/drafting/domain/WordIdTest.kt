package com.emm.mygame.ai.drafting.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class WordIdTest {
    @Test
    fun `a word id is never blank`() {
        assertThrows(IllegalArgumentException::class.java) { WordId(" ") }
    }

    @Test
    fun `a word id prints its bare value`() {
        assertEquals("give", WordId("give").toString())
    }
}
