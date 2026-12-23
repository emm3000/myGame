package com.emm.mygame.navigation

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import com.emm.mygame.Destination
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.account.VerificationResendResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EmailNoticeNavigationTest : AppNavigationFixture() {

    private val unverifiedSession: RestoreResult =
        RestoreResult.SignedIn(
            SignedInPlayer("player@example.com", isEmailVerified = false, scaffold = PlayerScaffold.Spanish),
        )

    private val noticeTitle: SemanticsMatcher = hasText(NOTICE_TITLE).and(isHeading())

    private val resendInSettings: SemanticsMatcher =
        hasText(RESEND).and(hasClickAction()).and(hasAnyAncestor(hasScrollAction()))

    private val settingsTitle: SemanticsMatcher = hasText("Ajustes").and(isHeading())

    @Test
    fun `an account with no verified email sees the notice and its resend in Settings`() {
        onSettingsReading(unverifiedSession)
        waitForLine(NOTICE_TITLE)

        composeRule.onNode(noticeTitle).performScrollTo().assertIsDisplayed()
        assertTrue(boundsOf(noticeTitle).top >= boundsOf(hasText(SIGN_OUT).and(hasClickAction())).bottom)
        composeRule.onNode(resendInSettings).performScrollTo().performClick()
        sessions.answerResend(VerificationResendResult.Sent)
        waitForLine(SENT)
        assertEquals(1, sessions.resendCount)
    }

    @Test
    fun `a verified account sees no notice in Settings`() {
        onSettingsReading(verifiedSession)
        composeRule.waitForIdle()

        composeRule.onAllNodes(hasText(NOTICE_TITLE)).assertCountEquals(0)
        composeRule.onAllNodes(hasText(RESEND)).assertCountEquals(0)
    }

    @Test
    fun `the notice leaves Settings once the email is verified in the mail app`() {
        onSettingsReading(unverifiedSession)
        waitedFor(noticeTitle)
        sessions.answerRestore(verifiedSession)

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText(NOTICE_TITLE)).fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNode(settingsTitle).assertIsDisplayed()
    }

    private fun onSettingsReading(session: RestoreResult) {
        repeat(SETTINGS_READS) { sessions.answerRestore(session) }
        showingStack(Destination.Home, Destination.Me)
        link("Ajustes").performClick()
        waitForLine(SIGN_OUT)
    }

    private fun boundsOf(matcher: SemanticsMatcher): Rect =
        composeRule.onNode(matcher).fetchSemanticsNode().boundsInRoot

    private companion object {
        const val NOTICE_TITLE: String = "Confirma tu correo"
        const val RESEND: String = "Reenviar"
        const val SENT: String = "Enviado. Revisa tu correo."
        const val SIGN_OUT: String = "Salir"
    }
}
