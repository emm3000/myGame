package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.placement.ChoiceId
import kotlin.time.Duration.Companion.hours
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EndTalkNavigationTest : SignedInScreenFixture() {

    private val talkLink: SemanticsMatcher = hasText("Habla de tu trabajo") and hasClickAction()

    private val schoolRecognition: DueReview.Recognition = DueReview.Recognition(
        wordId = WordId("lesson-1-1"),
        lesson = firstLesson,
        dueAt = readAt,
        word = "school",
        frame = listOf(FrameSpan(text = "The kids walk to school.", support = null)),
        choices = listOf(
            ReviewChoice(id = ChoiceId("0a1b2c3d"), gloss = "dinero"),
            ReviewChoice(id = ChoiceId("4e5f6a7b"), gloss = "escuela"),
        ),
    )

    private val hadSchool: ReviewAnswerResult = ReviewAnswerResult.Answered(
        ReviewVerdict.Correct(word = "school", gloss = "escuela", dueAt = readAt + 1.hours, retainedLesson = null),
    )

    private fun tap(matcher: SemanticsMatcher) {
        waitFor(matcher)
        composeRule.onNode(matcher).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun endOnSchoolHad(reviews: Destination) {
        learning.answerRead(ReviewsReadResult.Read(DueReviews(listOf(schoolRecognition), emptyList(), null, readAt)))
        learning.answerReview(hadSchool)
        learning.answerRead(
            ReviewsReadResult.Read(DueReviews(emptyList(), emptyList(), nextDueAt = readAt + 1.hours, readAt)),
        )
        showing(Destination.Home, reviews)
        tap(hasText("escuela"))
        tap(hasTestTag(INK_PILL) and hasText("Comprobar"))
        tap(hasTestTag(INK_PILL) and hasText("Siguiente"))
    }

    private fun openTalk() {
        tap(talkLink)
        waitFor(hasText("Yesterday I worked on…"))
    }

    private fun assertClosingReturnsTo(end: Destination) {
        endOnSchoolHad(end)
        openTalk()
        val whileTalking: List<Any>? = shownStack?.toList()

        composeRule.onNode(hasContentDescription("Cerrar")).performClick()
        composeRule.waitForIdle()

        waitFor(talkLink)
        assertEquals(
            listOf(listOf(Destination.Home, end, Destination.Talk), listOf(Destination.Home, end)),
            listOf(whileTalking, shownStack?.toList()),
        )
    }

    @Test
    fun `closing the talk returns to the end of the reviews it was opened from`() {
        assertClosingReturnsTo(Destination.Review)
    }

    @Test
    fun `closing the talk returns to the end of a lesson's own reviews`() {
        assertClosingReturnsTo(Destination.LessonReviews(firstLesson))
    }

    @Test
    fun `a talk first opened from the end starts the 30 days when Review has not drawn its button`() {
        endOnSchoolHad(Destination.Review)
        val startsBefore: Int = talks.periodStarts.size

        openTalk()

        assertEquals(listOf(0, 1), listOf(startsBefore, talks.periodStarts.size))
    }
}
