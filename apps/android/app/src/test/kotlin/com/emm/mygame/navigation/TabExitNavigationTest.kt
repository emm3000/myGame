package com.emm.mygame.navigation

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.navigation3.runtime.NavKey
import com.emm.mygame.Destination
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.placement.Placement
import com.emm.mygame.core.model.placement.PlacementReadResult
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
    fun `a second close of the missed words' practice leaves the end of the sitting in place`() {
        val sitting: Destination = Destination.LessonReviews(firstLesson)
        learning.answerRead(noReviews)
        showingStack(Destination.Home, sitting, Destination.PracticeMissed(listOf(WordId("lesson-1-1"))))

        closeTwiceWhileLeaving()

        assertEquals(listOf(Destination.Home, sitting), shownStack())
        waitForLine("No tienes nada que repasar ahora en esta lección.")
    }

    @Test
    fun `a second Done on the placement closes nothing opened on Home during its exit transition`() {
        repeat(2) { placements.answerRead(PlacementReadResult.Read(Placement.Closed(scores = emptyList()))) }
        showingStack(Destination.Home, Destination.Placement, learnerRead = wordsToRead)
        val done: SemanticsNodeInteraction = link("Continuar")
        composeRule.mainClock.autoAdvance = false
        done.performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.advanceTimeUntil {
            composeRule.onAllNodes(hasText("Seguir")).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(hasText("Seguir")).performSemanticsAction(SemanticsActions.OnClick)
        done.performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.autoAdvance = true

        assertEquals(listOf(Destination.Home, Destination.LessonWords(firstLesson)), shownStack())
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
        val leavingId: Int = waitedFor(close).fetchSemanticsNode().id
        val leavingClose = SemanticsMatcher("close of the leaving screen") { node: SemanticsNode -> node.id == leavingId }
        val closeButton: SemanticsNodeInteraction = composeRule.onNode(leavingClose)
        composeRule.mainClock.autoAdvance = false
        closeButton.performClick()
        repeat(2) { composeRule.mainClock.advanceTimeByFrame() }
        closeButton.performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }
}
