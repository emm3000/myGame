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
    fun `links back to Review from the reviews`() {
        learning.answerRead(noReviews)
        showingStack(Destination.Home, Destination.ReviewTab, Destination.Review, learnerRead = reviewsDue)
        waitForLine("Aún no tienes palabras que repasar.")

        assertLinksBackToReview()
    }

    @Test
    fun `closes a lesson's words over Review`() {
        onTheFirstLesson()

        waitedFor(hasContentDescription("Cerrar")).performClick()

        waitForReview()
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
}
