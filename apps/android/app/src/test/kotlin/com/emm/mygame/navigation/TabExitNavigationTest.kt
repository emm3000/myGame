package com.emm.mygame.navigation

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.core.model.account.RestoreResult
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TabExitNavigationTest : AppNavigationFixture() {

    private val close: SemanticsMatcher = hasContentDescription("Cerrar")

    @Test
    fun `links back to Review from the reviews`() {
        learning.answerRead(noReviews)
        showingStack(Destination.Home, Destination.ReviewTab, Destination.Review, learnerRead = reviewsDue)
        waitForLine("Aún no tienes palabras que repasar.")

        assertLinksBackToReview()
    }

    @Test
    fun `closes a lesson's words over Review`() {
        onTheFirstLesson()

        waitedFor(close).performClick()

        waitForReview()
    }

    @Test
    fun `a second close during a task's exit transition pops nothing more`() {
        onTheFirstLesson()

        closeTwiceWhileLeaving()

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), shownStack())
        waitForReview()
    }

    @Test
    fun `a second close of a lesson's reviews during their exit transition pops nothing more`() {
        learning.answerRead(noReviews)
        showingStack(Destination.Home, Destination.ReviewTab, Destination.LessonReviews(firstLesson))

        closeTwiceWhileLeaving()

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), shownStack())
        waitForReview()
    }

    @Test
    fun `back after a task has closed leaves the tab under it`() {
        onTheFirstLesson()
        waitedFor(close).performClick()
        waitForReview()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        composeRule.waitForIdle()
        assertEquals(listOf<NavKey>(Destination.Home), shownStack())
    }

    @Test
    fun `signs out from the foot of Settings`() {
        signedInOnSettings()

        composeRule.onNodeWithText("Salir").performScrollTo().performClick()
        sessions.answerSignOut()
        sessions.answerRestore(RestoreResult.SignedOut)

        waitForLine("Entrar")
        assertEquals(1, sessions.signOutCount)
    }

    @Test
    fun `keeps Settings shown when the Review tab is tapped while signing out`() {
        signedInOnSettings()
        composeRule.onNodeWithText("Salir").performScrollTo().performClick()
        composeRule.waitForIdle()

        tab("Repaso").performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasText("Ajustes").and(isHeading())).assertExists()
    }

    private fun closeTwiceWhileLeaving() {
        val closeButton: SemanticsNodeInteraction = waitedFor(close)
        composeRule.mainClock.autoAdvance = false
        closeButton.performClick()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        closeButton.performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }
}
