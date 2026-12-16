package com.emm.mygame.navigation

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.town.TownReadResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TodayNavigationTest : AppNavigationFixture() {

    @Test
    fun `a player with no town stays on Today, its first card the learner's next step`() {
        signedInReading(
            TownReadResult.NoTown,
            learnerRead = playedLearner(nextStep = LearnerNextStep.LessonToStudy(firstLesson, text = null)),
        )

        wayOn(STUDY_LESSON_ONE).assertIsDisplayed()
        composeRule.onAllNodes(hasText(NAMING_TITLE)).assertCountEquals(0)
    }

    @Test
    fun `Today opens with the first card when the town cannot be read, and asks for no town`() {
        signedInReading(
            TownReadResult.Unreachable,
            learnerRead = playedLearner(nextStep = LearnerNextStep.LessonToStudy(firstLesson, text = null)),
        )

        wayOn(STUDY_LESSON_ONE).assertIsDisplayed()
        assertEquals(0, towns.readCount)
    }

    @Test
    fun `Read the words on the first card opens the unread lesson's words`() {
        signedInReading(TownReadResult.Read(playedTown()), learnerRead = wordsToRead)
        repeat(2) { learning.answerRead(noReviews) }

        wayOn(READ_THE_WORDS).performClick()

        waitForLine("I drink water.")
    }

    @Test
    fun `a start on Today opens that lesson's words`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()

        learner.answerStart(LessonStartResult.Started(wordsToRead))

        waitForLine(FIRST_LESSON_FRAME)
    }

    @Test
    fun `back from a started lesson's words shows Today alone, its first card the reviews through those words`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        learner.answerStart(LessonStartResult.Started(wordsToRead))
        waitForLine(FIRST_LESSON_FRAME)

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        waitForLine(REVIEWS_DUE)
        wayOn(READ_THE_WORDS).assertIsDisplayed()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun `a start answered after the learner left Today opens nothing, then or on their return`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        tab("Aprender").performClick()
        waitForLine(LEARN_LESSON_ONE)

        learner.answerStart(LessonStartResult.Started(wordsToRead))
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
        tab("Hoy").performClick()

        waitForLine(REVIEWS_DUE)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
        wayOn(READ_THE_WORDS).assertIsDisplayed()
    }

    @Test
    fun `a start answered while Today gives way to another tab opens nothing`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        val learnTab: SemanticsNodeInteraction = tab("Aprender")
        composeRule.mainClock.autoAdvance = false
        learnTab.performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()

        learner.answerStart(LessonStartResult.Started(wordsToRead))
        composeRule.mainClock.autoAdvance = true

        waitForLine(LEARN_LESSON_ONE)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
    }

    @Test
    fun `a start the learner left Today during opens nothing after a return too quick to see the other tab`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        val learnTab: SemanticsNodeInteraction = tab("Aprender")
        val todayTab: SemanticsNodeInteraction = tab("Hoy")
        composeRule.mainClock.autoAdvance = false
        learnTab.performClick()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        todayTab.performClick()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.mainClock.autoAdvance = true

        learner.answerStart(LessonStartResult.Started(wordsToRead))

        waitForLine(REVIEWS_DUE)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
    }

    @Test
    fun `two taps on Study start one lesson and open its words once`() {
        onTodayWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performTouchInput { doubleClick() }
        learner.answerStart(LessonStartResult.Started(wordsToRead))
        waitForLine(FIRST_LESSON_FRAME)

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        waitForLine(REVIEWS_DUE)
        assertEquals(listOf(firstLesson), learner.lessonStarts)
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun `a task screen draws no bar`() {
        signedInReading(TownReadResult.Read(playedTown()), learnerRead = wordsToRead)
        repeat(2) { learning.answerRead(noReviews) }
        wayOn(READ_THE_WORDS).performClick()
        waitForLine("I drink water.")

        composeRule.onAllNodes(hasTestTag(NAVIGATION_BAR)).assertCountEquals(0)
    }

    @Test
    fun `Learn carries the count the reviews hold`() {
        signedInReading(
            TownReadResult.Read(playedTown()),
            learnerRead = playedLearner(nextStep = LearnerNextStep.Reviews(count = 3, readFirst = emptyList())),
        )

        waitedFor(
            hasContentDescription("Aprender, Repasos pendientes: 3").and(hasAnyAncestor(hasTestTag(NAVIGATION_BAR))),
        )
    }

    private fun onTodayWithALessonToStudy() {
        signedInReading(
            TownReadResult.NoTown,
            learnerRead = playedLearner(nextStep = LearnerNextStep.LessonToStudy(firstLesson, text = null)),
            learnerReads = READS_ON_ARRIVAL,
        )
        wayOn(STUDY_LESSON_ONE).assertIsDisplayed()
        answeringTheLearner(wordsToRead)
        repeat(2) { learning.answerRead(noReviews) }
    }

    private companion object {
        const val FIRST_LESSON_FRAME: String = "I drink water."
        const val REVIEWS_DUE: String = "Repasos pendientes: 5"
        const val LEARN_LESSON_ONE: String = "Lección 1"
        const val STUDY_LESSON_ONE: String = "Estudiar la lección 1"
        const val READ_THE_WORDS: String = "Leer las palabras"
    }
}
