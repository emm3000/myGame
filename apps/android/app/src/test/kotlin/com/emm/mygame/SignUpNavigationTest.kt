package com.emm.mygame

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.mygame.core.designsystem.navigation.NAVIGATION_BAR
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.account.RestoreResult
import com.emm.mygame.core.model.account.SignUpResult
import com.emm.mygame.core.model.account.SignedInPlayer
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.navigation.AppNavigation
import kotlin.time.Instant
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SignUpNavigationTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val sessions: FakeSessionRepository = FakeSessionRepository()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val tabs: SemanticsMatcher = hasClickAction() and hasAnyAncestor(hasTestTag(NAVIGATION_BAR))

    private val app: FakeAppGraph =
        FakeAppGraph(fakePortBindings(sessions = sessions, learner = learner))

    @Test
    fun `a new account opens on Today with lesson 1 and is asked for no town's name`() {
        sessions.answerRestore(RestoreResult.SignedOut)
        sessions.answerSignUp(
            SignUpResult.SignedIn(
                SignedInPlayer("elena@example.com", isEmailVerified = true, scaffold = PlayerScaffold.Spanish),
            ),
        )
        repeat(READS_AVAILABLE) { learner.answerRead(LearnerReadResult.Read(newLearner)) }
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(reminderTaps = emptyFlow(), mailedLinks = emptyFlow())
                }
            }
        }
        waitForLine("Crea tu cuenta")
        composeRule.onNodeWithText("Crea tu cuenta").performScrollTo().performClick()
        waitForLine("Crear cuenta")

        textField("Correo").performTextInput("elena@example.com")
        textField("Contraseña").performTextInput("hierro-y-lana")
        composeRule.onNodeWithText("Crear cuenta").performScrollTo().performClick()

        waitForLine("Estudiar la lección 1")
        assertNoTabAsksForAName()
    }

    private fun assertNoTabAsksForAName() {
        repeat(composeRule.onAllNodes(tabs).fetchSemanticsNodes().size) { tab: Int ->
            composeRule.onAllNodes(tabs)[tab].performClick()
            composeRule.waitForIdle()
            composeRule.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        }
    }

    private fun textField(label: String): SemanticsNodeInteraction =
        composeRule.onNode(hasSetTextAction() and hasContentDescription(label))

    private fun waitForLine(line: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val READS_AVAILABLE: Int = 5
        const val WAIT_MILLIS: Long = 5_000
        val firstLesson: LessonId = LessonId("lesson-1")
        val newLearner: LearnerSnapshot = learnerOf(
            readAt = Instant.parse("2026-11-05T10:00:00Z"),
            lessons = listOf(learnerLessonOf(firstLesson)),
            nextStep = LearnerNextStep.LessonToStudy(firstLesson, text = null),
        )
    }
}
