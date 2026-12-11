package com.emm.mygame.ai.drafting.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class LessonIdTest {
    @Test
    fun `a lesson id is never blank`() {
        assertThrows(IllegalArgumentException::class.java) { LessonId(" ") }
    }

    @Test
    fun `a lesson id prints its bare value`() {
        assertEquals("home-3", LessonId("home-3").toString())
    }
}
