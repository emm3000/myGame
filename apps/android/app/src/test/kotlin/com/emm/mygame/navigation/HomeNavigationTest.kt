package com.emm.mygame.navigation

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.placement.Placement
import com.emm.mygame.core.model.placement.PlacementReadResult
import com.emm.mygame.core.testing.reviewsStepOf
import com.emm.mygame.learnerLessonOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class HomeNavigationTest : AppNavigationFixture() {

    @Test
    fun `signing in opens Home, its open card the learner's next step`() {
        signedInReading(
            learnerRead = playedLearner(nextStep = LearnerNextStep.LessonToStudy(firstLesson)),
        )

        wayOn(STUDY_LESSON_ONE).assertIsDisplayed()
    }

    @Test
    fun `Go on, on the open card, opens the unread lesson's words`() {
        signedInReading(learnerRead = wordsToRead)
        repeat(2) { learning.answerRead(noReviews) }

        wayOn(GO_ON).performClick()

        waitForLine("I drink water.")
    }

    @Test
    fun `a start on Home opens that lesson's words`() {
        onHomeWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()

        learner.answerStart(LessonStartResult.Started(wordsToRead))

        waitForLine(FIRST_LESSON_FRAME)
    }

    @Test
    fun `back from a started lesson's words shows Home alone, its open card those words to read`() {
        onHomeWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        learner.answerStart(LessonStartResult.Started(wordsToRead))
        waitForLine(FIRST_LESSON_FRAME)

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        waitForLine(GO_ON)
        wayOn(GO_ON).assertIsDisplayed()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun `a start answered after the learner left Home opens nothing, then or on their return`() {
        onHomeWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        tab("Repaso").performClick()
        waitForReview()

        learner.answerStart(LessonStartResult.Started(wordsToRead))
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
        tab("Inicio").performClick()

        waitForLine(GO_ON)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
        wayOn(GO_ON).assertIsDisplayed()
    }

    @Test
    fun `a start answered while Home gives way to another tab opens nothing`() {
        onHomeWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        val reviewTab: SemanticsNodeInteraction = tab("Repaso")
        composeRule.mainClock.autoAdvance = false
        reviewTab.performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()

        learner.answerStart(LessonStartResult.Started(wordsToRead))
        composeRule.mainClock.autoAdvance = true

        waitForReview()
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
    }

    @Test
    fun `a start the learner left Home during opens nothing after a return too quick to see the other tab`() {
        onHomeWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performClick()
        val reviewTab: SemanticsNodeInteraction = tab("Repaso")
        val homeTab: SemanticsNodeInteraction = tab("Inicio")
        composeRule.mainClock.autoAdvance = false
        reviewTab.performClick()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        homeTab.performClick()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.mainClock.autoAdvance = true

        learner.answerStart(LessonStartResult.Started(wordsToRead))

        waitForLine(GO_ON)
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(FIRST_LESSON_FRAME)).assertCountEquals(0)
    }

    @Test
    fun `two taps on Study start one lesson and open its words once`() {
        onHomeWithALessonToStudy()
        wayOn(STUDY_LESSON_ONE).performTouchInput { doubleClick() }
        learner.answerStart(LessonStartResult.Started(wordsToRead))
        waitForLine(FIRST_LESSON_FRAME)

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        waitForLine(GO_ON)
        assertEquals(listOf(firstLesson), learner.lessonStarts)
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }

    @Test
    fun `a task screen draws no bar`() {
        signedInReading(learnerRead = wordsToRead)
        repeat(2) { learning.answerRead(noReviews) }
        wayOn(GO_ON).performClick()
        waitForLine("I drink water.")

        composeRule.onAllNodes(hasTestTag(NAVIGATION_BAR)).assertCountEquals(0)
    }

    @Test
    fun `Review carries the count the reviews hold`() {
        signedInReading(
            learnerRead = playedLearner(
                nextStep = reviewsStepOf(count = 3),
            ),
        )

        waitedFor(
            hasContentDescription("Repaso, Repasos pendientes: 3").and(hasAnyAncestor(hasTestTag(NAVIGATION_BAR))),
        )
    }

    @Test
    fun `Home draws the placement's offer while the server offers it`() {
        placements.answerRead(PlacementReadResult.Read(Placement.Offered))
        signedInReading()

        link("Hacer la prueba de nivel").assertExists()
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `Home at font scale 2 shows the placement's offer to a new learner with no scroll`() {
        placements.answerRead(PlacementReadResult.Read(Placement.Offered))
        signedInReading()

        composeRule.onNode(hasText("Prueba de nivel")).assertIsDisplayed()
    }

    @Test
    fun `Review draws no placement's offer`() {
        repeat(2) { placements.answerRead(PlacementReadResult.Read(Placement.Offered)) }
        signedInReading()

        tab("Repaso").performClick()
        waitForReview()

        composeRule.onAllNodes(hasText("Hacer la prueba de nivel")).assertCountEquals(0)
    }

    @Test
    fun `Home keeps its place across Home, Review, Home while now has not moved`() {
        val lessonAhead: LessonId = LessonId("lesson-2")
        signedInReading(
            learnerRead = playedLearner(
                lessons = listOf(learnerLessonOf(firstLesson), learnerLessonOf(lessonAhead)),
                nextStep = LearnerNextStep.LessonToStudy(firstLesson),
            ),
        )
        waitedFor(hasScrollToNodeAction()).performScrollToNode(hasText("Lección 2"))
        link("Lección 2").performClick()
        link(STUDY_LESSON_TWO).assertIsDisplayed()

        tab("Repaso").performClick()
        waitForReview()
        tab("Inicio").performClick()

        link(STUDY_LESSON_TWO).assertIsDisplayed()
        composeRule.onAllNodes(hasText(STUDY_LESSON_ONE)).assertCountEquals(0)
    }

    private fun onHomeWithALessonToStudy() {
        signedInReading(
            learnerRead = playedLearner(nextStep = LearnerNextStep.LessonToStudy(firstLesson)),
            learnerReads = READS_ON_ARRIVAL,
        )
        wayOn(STUDY_LESSON_ONE).assertIsDisplayed()
        answeringTheLearner(wordsToRead)
        repeat(2) { learning.answerRead(noReviews) }
    }

    private companion object {
        const val FIRST_LESSON_FRAME: String = "I drink water."
        const val STUDY_LESSON_ONE: String = "Estudiar la lección 1"
        const val STUDY_LESSON_TWO: String = "Estudiar la lección 2"
        const val GO_ON: String = "Seguir"
    }
}
