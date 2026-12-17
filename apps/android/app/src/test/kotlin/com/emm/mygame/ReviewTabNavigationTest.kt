package com.emm.mygame

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.testing.reviewsStepOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReviewTabNavigationTest : SignedInScreenFixture() {

    @Test
    fun `Start the reviews on Review opens the reviews above it`() {
        learning.answerRead(ReviewsReadResult.Read(noCards))
        showing(
            Destination.Home,
            Destination.ReviewTab,
            learnerRead = learnerOf(
                readAt,
                lessons = listOf(learnerLessonOf(LessonId("lesson-1"))),
                nextStep = reviewsStepOf(count = 3),
            ),
        )
        waitFor(hasText(START_REVIEWS))

        composeRule.onNode(hasText(START_REVIEWS)).performScrollTo().performClick()

        composeRule.waitUntil(WAIT_MILLIS) { shownStack?.lastOrNull() == Destination.Review }
        assertEquals(listOf(Destination.Home, Destination.ReviewTab, Destination.Review), shownStack?.toList())
    }

    private companion object {
        const val START_REVIEWS: String = "Empezar los repasos"
    }
}
