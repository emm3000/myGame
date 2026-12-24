package com.emm.mygame

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.navigation.AppNavigation
import com.emm.mygame.talk.FinishedTalksFile
import java.io.File
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TalkCountSignOutTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val talks: FinishedTalksFile by lazy {
        FinishedTalksFile(File(folder.root, "finished-talks"), Dispatchers.IO)
    }

    private val app: FakeAppGraph by lazy { FakeAppGraph(fakePortBindings(sessions = sessions, talks = talks)) }

    private val middayOfTheStart: Instant = Instant.parse("2026-12-28T12:00:00Z")

    private var shownStack: NavBackStack<NavKey>? = null

    private fun showSettings() {
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(
                        reminderTaps = emptyFlow(),
                        mailedLinks = emptyFlow(),
                        backStack = rememberNavBackStack(Destination.Home, Destination.Me, Destination.Settings)
                            .also { stack: NavBackStack<NavKey> -> shownStack = stack },
                    )
                }
            }
        }
    }

    private fun waitForLine(line: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `a sign-out does not lower the count`() {
        talks.startPeriod(middayOfTheStart)
        repeat(2) { talks.add(TalkTask.DailyUpdate, middayOfTheStart) }
        showSettings()
        waitForLine(TWO_TALKS)

        composeRule.onNodeWithText("Salir").performScrollTo().performClick()
        composeRule.waitForIdle()
        repeat(SIGNED_OUT_READS) { sessions.answerRestore(RestoreResult.SignedOut) }
        sessions.answerSignOut()
        waitForLine("Entra")
        composeRule.runOnIdle { shownStack?.add(Destination.Settings) }

        waitForLine(TWO_TALKS)
    }

    private companion object {
        const val SIGNED_OUT_READS: Int = 3
        const val WAIT_MILLIS: Long = 5_000
        const val TWO_TALKS: String = "Charlas terminadas del 28 dic al 26 ene: 2. La última: 28 dic."
    }
}
