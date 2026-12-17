package com.emm.mygame.navigation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignedInPlayer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

@RunWith(ParameterizedRobolectricTestRunner::class)
class EmailNoticeElsewhereNavigationTest(private val screen: NoticeFreeScreen) : AppNavigationFixture() {

    private val unverifiedSession: RestoreResult =
        RestoreResult.SignedIn(
            SignedInPlayer("player@example.com", isEmailVerified = false, scaffold = PlayerScaffold.Spanish),
        )

    @Test
    fun `an account with no verified email sees no notice here`() {
        showingReading(unverifiedSession)

        composeRule.onAllNodes(hasText(NOTICE_TITLE)).assertCountEquals(0)
        composeRule.onAllNodes(hasText(RESEND)).assertCountEquals(0)
    }

    @Test
    fun `a verified account sees no notice here`() {
        showingReading(verifiedSession)

        composeRule.onAllNodes(hasText(NOTICE_TITLE)).assertCountEquals(0)
        composeRule.onAllNodes(hasText(RESEND)).assertCountEquals(0)
    }

    private fun showingReading(session: RestoreResult) {
        sessions.answerRestore(session)
        learning.answerRead(noReviews)
        showingStack(*screen.stack.toTypedArray())
        waitedFor(screen.shown)
        composeRule.waitForIdle()
    }

    companion object {
        private const val NOTICE_TITLE: String = "Confirma tu correo"
        private const val RESEND: String = "Reenviar"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun screens(): List<NoticeFreeScreen> = NoticeFreeScreen.entries
    }
}
