package com.emm.mygame.navigation

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import com.emm.mygame.core.model.town.TownReadResult
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonVoiceNavigationTest : AppNavigationFixture() {

    @Test
    fun `Listen tapped while Today fades out keeps speaking once Today is gone`() {
        signedInReading(TownReadResult.NoTown, learnerRead = wordsToRead)
        repeat(2) { learning.answerRead(noReviews) }
        val readTheWords: SemanticsNodeInteraction = wayOn("Leer las palabras")
        composeRule.mainClock.autoAdvance = false
        readTheWords.performClick()
        repeat(FADE_STEPS) {
            composeRule.mainClock.advanceTimeBy(FADE_STEP_MILLIS)
            composeRule.waitForIdle()
        }

        composeRule.onNode(hasText("Escuchar").and(hasClickAction())).performClick()
        val heardInTheFade: Pair<Int, Boolean> = voice.said.size to voice.isSpeaking
        composeRule.mainClock.advanceTimeBy(PAST_FADE_MILLIS)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(listOf(1 to true, 1 to true), listOf(heardInTheFade, voice.said.size to voice.isSpeaking))
    }

    private companion object {
        const val FADE_STEPS: Int = 4
        const val FADE_STEP_MILLIS: Long = 100
        const val PAST_FADE_MILLIS: Long = 2_000
    }
}
