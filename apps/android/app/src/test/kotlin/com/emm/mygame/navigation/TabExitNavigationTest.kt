package com.emm.mygame.navigation

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.Destination
import com.emm.mygame.core.model.account.RestoreResult
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TabExitNavigationTest : AppNavigationFixture() {

    @Test
    fun `links back to Learn from the reviews`() {
        learning.answerRead(noReviews)
        showingStack(Destination.Today, Destination.Lessons, Destination.Review, learnerRead = reviewsDue)
        waitForLine("Aún no tienes palabras que repasar.")

        assertLinksBackToLearn()
    }

    @Test
    fun `closes a lesson's words over Learn`() {
        onTheFirstLesson()

        waitedFor(hasContentDescription("Cerrar")).performClick()

        waitForLearn()
    }

    @Test
    fun `signs out from the foot of Me`() {
        signedInOnMe()

        composeRule.onNodeWithText("Salir").performScrollTo().performClick()
        sessions.answerSignOut()
        sessions.answerRestore(RestoreResult.SignedOut)

        waitForLine("Entrar")
        assertEquals(1, sessions.signOutCount)
    }

    @Test
    fun `keeps Me shown when the Learn tab is tapped while signing out`() {
        signedInOnMe()
        composeRule.onNodeWithText("Salir").performScrollTo().performClick()
        composeRule.waitForIdle()

        tab("Aprender").performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasText("Yo").and(isHeading())).assertExists()
    }
}
