package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReviewEndNavigationTest : SignedInScreenFixture() {

    private val readingLearner: LearnerSnapshot = learnerOf(
        readAt,
        lessons = listOf(
            learnerLessonOf(firstLesson, listOf(learnerWordOf("water", "agua", WATER_FRAME))),
        ),
    )

    private fun wayOn(label: String): SemanticsMatcher =
        hasTestTag(INK_PILL).and(hasContentDescription(label, substring = true).or(hasText(label)))

    @Test
    fun `a lesson's reviews return to Today at their end, with its words popped`() {
        showing(
            Destination.Today,
            Destination.LessonWords(firstLesson),
            learnerRead = readingLearner,
        )
        listOf(OUT_LOUD, SHOW).forEach { label: String ->
            waitFor(wayOn(label))
            composeRule.onNode(wayOn(label)).performScrollTo().performClick()
        }
        waitFor(wayOn(START_REVIEWS))
        learning.answerRead(ReviewsReadResult.Read(noCards))

        composeRule.onNode(wayOn(START_REVIEWS)).performScrollTo().performClick()
        waitFor(wayOn(CONTINUE))
        composeRule.onNode(wayOn(CONTINUE)).performScrollTo().performClick()

        composeRule.waitUntil(WAIT_MILLIS) { shownStack?.lastOrNull() == Destination.Today }
        assertEquals(listOf(Destination.Today), shownStack?.toList())
    }

    private companion object {
        const val WATER_FRAME: String = "I drink water."
        const val OUT_LOUD: String = "Ahora dilas en voz alta"
        const val SHOW: String = "Ya la dije. Mostrarla"
        const val START_REVIEWS: String = "Empezar los repasos"
        const val CONTINUE: String = "Continuar"
    }
}
