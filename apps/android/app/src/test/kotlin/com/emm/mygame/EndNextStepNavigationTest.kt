package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.testing.reviewsStepOf
import kotlin.time.Duration.Companion.hours
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EndNextStepNavigationTest : SignedInScreenFixture() {

    private val secondLesson: LessonId = LessonId("lesson-2")

    private fun learnerBefore(step: LearnerNextStep): LearnerSnapshot = learnerOf(
        readAt,
        lessons = listOf(learnerLessonOf(firstLesson), learnerLessonOf(secondLesson)),
        nextStep = step,
    )

    private fun endBefore(step: LearnerNextStep, vararg under: Destination) {
        repeat(READS_AVAILABLE) {
            learning.answerRead(ReviewsReadResult.Read(noCards.copy(nextDueAt = readAt + 1.hours)))
        }
        showing(*under, learnerRead = learnerBefore(step))
    }

    private fun tap(label: String) {
        val button: SemanticsMatcher = hasTestTag(INK_PILL) and hasText(label)
        waitFor(button)
        composeRule.onNode(button).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `the next lesson opens its words in the place of the reviews, once the server starts it`() {
        val toStudy: LearnerNextStep = LearnerNextStep.LessonToStudy(secondLesson)
        endBefore(toStudy, Destination.Home, Destination.ReviewTab, Destination.Review)
        learner.answerStart(LessonStartResult.Started(learnerBefore(reviewsStepOf(count = 1))))

        tap("Estudiar la lección 2")

        composeRule.waitUntil(WAIT_MILLIS) { shownStack?.lastOrNull() != Destination.Review }
        assertEquals(
            listOf(Destination.Home, Destination.ReviewTab, Destination.LessonWords(secondLesson)),
            shownStack?.toList(),
        )
    }

    @Test
    fun `Go on opens the words of a begun lesson in the place of the reviews`() {
        val begun: LearnerNextStep = reviewsStepOf(count = 2, readFirst = listOf(secondLesson))
        endBefore(begun, Destination.Home, Destination.Review)

        tap("Seguir")

        assertEquals(listOf(Destination.Home, Destination.LessonWords(secondLesson)), shownStack?.toList())
    }

    @Test
    fun `the third part of a lesson gives its place to the reviews that are due`() {
        endBefore(reviewsStepOf(count = 2), Destination.Home, Destination.LessonReviews(firstLesson))

        tap("Empezar los repasos")

        assertEquals(listOf(Destination.Home, Destination.Review), shownStack?.toList())
    }
}
