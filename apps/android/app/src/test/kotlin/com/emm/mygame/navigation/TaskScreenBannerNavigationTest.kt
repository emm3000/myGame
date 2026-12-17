package com.emm.mygame.navigation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.mygame.Destination
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignedInPlayer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner

@RunWith(ParameterizedRobolectricTestRunner::class)
class TaskScreenBannerNavigationTest(private val task: TaskScreen) : AppNavigationFixture() {

    private val unverifiedSession: RestoreResult =
        RestoreResult.SignedIn(
            SignedInPlayer("player@example.com", isEmailVerified = false, scaffold = PlayerScaffold.Spanish),
        )

    @Test
    fun `an unverified player sees no banner on a task screen`() {
        showingTask()

        composeRule.onAllNodes(hasText(BANNER_LINE)).assertCountEquals(0)
        composeRule.onAllNodes(hasText(RESEND)).assertCountEquals(0)
    }

    @Test
    fun `an unverified player sees the banner again on the way back from a task screen`() {
        showingTask()

        composeRule.onNode(task.exit).performClick()
        waitForLine(BANNER_LINE)

        composeRule.onNodeWithText(BANNER_LINE).assertIsDisplayed()
    }

    private fun showingTask() {
        learning.answerRead(noReviews)
        sessions.answerRestore(unverifiedSession)
        showingStack(Destination.Home, Destination.ReviewTab, task.shown)
        waitedFor(task.exit)
        composeRule.waitForIdle()
    }

    companion object {
        private const val BANNER_LINE: String = "Confirma tu correo"
        private const val RESEND: String = "Reenviar"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun tasks(): List<TaskScreen> = TaskScreen.entries
    }
}
