package com.emm.mygame

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.call.FinishedCallsFile
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.navigation.AppNavigation
import java.io.File
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CallCountSignOutTest {

    @get:Rule
    val folder: TemporaryFolder = TemporaryFolder()

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val file: File by lazy { File(folder.root, "finished-calls") }

    private val finishedCalls: FinishedCallsFile by lazy { FinishedCallsFile(file, Dispatchers.IO) }

    private val app: FakeAppGraph by lazy {
        FakeAppGraph(fakePortBindings(sessions = sessions, finishedCalls = finishedCalls))
    }

    private fun showSettings() {
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(
                        reminderTaps = emptyFlow(),
                        mailedLinks = emptyFlow(),
                        backStack = rememberNavBackStack(Destination.Home, Destination.Me, Destination.Settings),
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
    fun `a sign-out keeps the finished calls`() {
        finishedCalls.add(Instant.parse("2026-12-28T12:00:00Z"))
        composeRule.waitUntil(WAIT_MILLIS) { file.exists() }
        showSettings()
        waitForLine("Salir")

        composeRule.onNodeWithText("Salir").performScrollTo().performClick()
        composeRule.waitForIdle()
        repeat(SIGNED_OUT_READS) { sessions.answerRestore(RestoreResult.SignedOut) }
        sessions.answerSignOut()
        waitForLine("Entra")

        assertEquals(listOf("finished 2026-12-28T12:00:00Z"), file.readLines().filter(String::isNotBlank))
    }

    private companion object {
        const val SIGNED_OUT_READS: Int = 3
        const val WAIT_MILLIS: Long = 5_000
    }
}
