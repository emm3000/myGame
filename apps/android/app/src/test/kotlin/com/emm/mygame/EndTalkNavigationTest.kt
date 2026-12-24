package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EndTalkNavigationTest : SignedInScreenFixture() {

    private val talkLink: SemanticsMatcher = hasText("Habla de tu trabajo") and hasClickAction()

    private fun tap(matcher: SemanticsMatcher) {
        waitFor(matcher)
        composeRule.onNode(matcher).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun endOnSchoolHad(reviews: Destination) {
        learning.answerSchoolHad(firstLesson, readAt)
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
