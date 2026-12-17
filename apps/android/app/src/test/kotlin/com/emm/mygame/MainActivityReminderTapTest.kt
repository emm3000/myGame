package com.emm.mygame

import android.content.Intent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.performClick
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignedInPlayer
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = ReminderTapApplication::class)
class MainActivityReminderTapTest {

    @get:Rule
    val composeRule: ComposeTestRule = createEmptyComposeRule()

    private val application: ReminderTapApplication = RuntimeEnvironment.getApplication() as ReminderTapApplication

    @Before
    fun restoreASession() {
        application.sessions.answerRestore(
            RestoreResult.SignedIn(
                SignedInPlayer("ines@example.com", isEmailVerified = true, scaffold = PlayerScaffold.Spanish),
            ),
        )
    }

    @Test
    fun `a tap of a reminder opens Home alone`() {
        Robolectric.buildActivity(MainActivity::class.java, reminderTap()).setup()

        assertOnHomeAlone()
    }

    @Test
    fun `a tap that reaches the open app opens Home alone`() {
        val activity: ActivityController<MainActivity> = Robolectric.buildActivity(MainActivity::class.java).setup()
        openMe()

        activity.newIntent(reminderTap())

        assertOnHomeAlone()
    }

    @Test
    fun `a launch from Recents opens no reminder line`() {
        val replayed: Intent = reminderTap().addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        Robolectric.buildActivity(MainActivity::class.java, replayed).setup()

        assertOnHomeAlone()
    }

    @Test
    fun `a recreated activity opens no reminder line again`() {
        val activity: ActivityController<MainActivity> =
            Robolectric.buildActivity(MainActivity::class.java, reminderTap()).setup()
        openMe()

        composeRule.runOnIdle { activity.recreate() }

        waitForLine(DARK_PICK)
    }

    private fun openMe() {
        waitFor(hasContentDescription(ME_TAB).and(hasClickAction()))
        composeRule.onNode(hasContentDescription(ME_TAB).and(hasClickAction())).performClick()
        waitForLine(DARK_PICK)
    }

    private fun reminderTap(): Intent =
        Intent(application, MainActivity::class.java).putExtra(MainActivity.STUDY_REMINDER_TAP, true)

    private fun waitForLine(line: String) {
        waitFor(hasText(line))
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertOnHomeAlone() {
        waitFor(hasText(HOME_TITLE).and(isHeading()))
        composeRule.onAllNodes(hasText(HOME_TITLE).and(hasClickAction())).assertCountEquals(0)
    }

    private companion object {
        const val WAIT_MILLIS: Long = 5_000
        const val HOME_TITLE: String = "Inicio"
        const val ME_TAB: String = "Yo"
        const val DARK_PICK: String = "Oscuro"
    }
}
