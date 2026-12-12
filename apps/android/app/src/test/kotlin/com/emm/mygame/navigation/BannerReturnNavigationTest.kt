package com.emm.mygame.navigation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.mygame.Destination
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.account.VerificationResendResult
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BannerReturnNavigationTest : AppNavigationFixture() {

    private val unverifiedSession: RestoreResult =
        RestoreResult.SignedIn(
            SignedInPlayer("player@example.com", isEmailVerified = false, scaffold = PlayerScaffold.Spanish),
        )

    @Test
    fun `opening a task screen and coming back reads the session no extra time`() {
        unverifiedOnToday()

        openReviews()
        backToToday()

        assertEquals(1, sessions.restoreCount)
    }

    @Test
    fun `a resend still sending when a task screen opens is still sending on the way back`() {
        unverifiedOnToday()
        composeRule.onNodeWithText(RESEND).performClick()

        openReviews()
        backToToday()

        waitedFor(hasStateDescription(SENDING)).assertIsDisplayed()
        assertEquals(1, sessions.resendCount)
    }

    @Test
    fun `a resend sent before a task screen opens still reads sent on the way back`() {
        unverifiedOnToday()
        resendAnswering(VerificationResendResult.Sent, line = SENT)

        openReviews()
        backToToday()

        composeRule.onNodeWithText(SENT).assertIsDisplayed()
    }

    @Test
    fun `a resend that failed before a task screen opens still reads failed on the way back`() {
        unverifiedOnToday()
        resendAnswering(VerificationResendResult.MailNotSent, line = NOT_SENT)

        openReviews()
        backToToday()

        composeRule.onNodeWithText(NOT_SENT).assertIsDisplayed()
    }

    @Test
    fun `a resend answered while a task screen is open reads sent on the way back`() {
        unverifiedOnToday()
        composeRule.onNodeWithText(RESEND).performClick()
        openReviews()

        sessions.answerResend(VerificationResendResult.Sent)
        backToToday()

        composeRule.onNodeWithText(SENT).assertIsDisplayed()
    }

    private fun resendAnswering(answer: VerificationResendResult, line: String) {
        composeRule.onNodeWithText(RESEND).performClick()
        sessions.answerResend(answer)
        waitForLine(line)
    }

    private fun unverifiedOnToday() {
        learning.answerRead(noReviews)
        sessions.answerRestore(unverifiedSession)
        showingStack(Destination.Today, learnerRead = reviewsDue)
        waitForLine(BANNER_LINE)
    }

    private fun openReviews() {
        wayOn("Empezar los repasos").performClick()
        link("Hoy")
        composeRule.waitForIdle()
        composeRule.onAllNodes(hasText(BANNER_LINE)).assertCountEquals(0)
    }

    private fun backToToday() {
        link("Hoy").performClick()
        tab("Hoy")
        composeRule.waitForIdle()
    }

    private companion object {
        const val BANNER_LINE: String = "Confirma tu correo"
        const val RESEND: String = "Reenviar"
        const val SENDING: String = "Enviando"
        const val SENT: String = "Enviado. Revisa tu correo."
        const val NOT_SENT: String = "No hemos podido enviarlo."
    }
}
