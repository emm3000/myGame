package com.emm.mygame.navigation

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.rememberNavBackStack
import com.emm.mygame.Destination
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.town.TownReadResult
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner

private val ringWording: Regex = Regex("\\d+ de \\d+ palabras? aprendidas?")

private val ringLine: SemanticsMatcher = SemanticsMatcher("the ring's line") { node ->
    node.config.getOrElseNullable(SemanticsProperties.Text) { null }
        .orEmpty()
        .any { line -> ringWording.matches(line.text) }
}

@RunWith(RobolectricTestRunner::class)
class RingCountNavigationTest : AppNavigationFixture() {

    @Test
    fun `hides the ring while the count is null`() {
        signedInAtTown(learnerRead = playedLearner(retainedWords = null))

        composeRule.onAllNodes(ringLine).assertCountEquals(0)
    }

    @Test
    fun `shows the retained words in the ring`() {
        signedInAtTown(learnerRead = playedLearner(retainedWords = threeOfFive))

        ring(THREE_OF_FIVE).assertIsDisplayed()
    }

    @Test
    fun `shows the ring on a screen under the town home`() {
        signedInAtTown(learnerRead = playedLearner(retainedWords = threeOfFive))
        composeRule.onNode(hasText("Escuela") and hasClickAction() and !isSelectable()).performScrollTo().performClick()
        composeRule.onNodeWithText("Ir a tus lecciones").performScrollTo().performClick()
        waitForLine(LEARN_LESSON_ONE)

        ring(THREE_OF_FIVE).assertIsDisplayed()
    }

    @Test
    fun `reads the count to TalkBack once`() {
        signedInAtTown(learnerRead = playedLearner(retainedWords = threeOfFive))

        composeRule.onAllNodesWithText(THREE_OF_FIVE).assertCountEquals(1)
    }

    @Test
    fun `names a lesson of one word in the singular`() {
        signedInAtTown(learnerRead = playedLearner(retainedWords = LearnerSnapshot.RetainedWords(count = 0, total = 1)))

        ring("0 de 1 palabra aprendida").assertIsDisplayed()
    }

    @Test
    fun `leaves the learner read to Learn, which reads the learner`() {
        signedInAtTown(learnerRead = playedLearner(retainedWords = threeOfFive))
        composeRule.onNode(hasText("Escuela") and hasClickAction() and !isSelectable()).performScrollTo().performClick()
        composeRule.waitForIdle()
        val readsOnTheTown: Int = learner.readCount

        composeRule.onNodeWithText("Ir a tus lecciones").performScrollTo().performClick()
        waitForLine(LEARN_LESSON_ONE)

        assertEquals(readsOnTheTown + 1, learner.readCount)
    }

    @Test
    fun `reads the learner for the ring over a screen that reads none`() {
        repeat(READS_ON_ARRIVAL) { answeringRetained(threeOfFive) }

        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(
                        reminderTaps = emptyFlow(),
                        mailedLinks = emptyFlow(),
                        backStack = rememberNavBackStack(Destination.Today, Destination.Settings),
                    )
                }
            }
        }
        waitForRing(THREE_OF_FIVE)

        assertEquals(READS_ON_ARRIVAL, learner.readCount)
    }

    @Test
    fun `draws a count fallen back on a screen that reads none`() {
        repeat(SESSION_READS) { sessions.answerRestore(verifiedSession) }
        towns.answerRead(TownReadResult.Read(playedTown()))
        repeat(READS_ON_ARRIVAL) { answeringRetained(threeOfFive) }
        composeRule.setContent {
            MyGameTheme {
                KoinIsolatedContext(context = app.graph) {
                    AppNavigation(reminderTaps = emptyFlow(), mailedLinks = emptyFlow())
                }
            }
        }
        waitForRing(THREE_OF_FIVE)
        answeringRetained(LearnerSnapshot.RetainedWords(count = 2, total = 5))

        tab("Yo").performClick()

        waitForRing("2 de 5 palabras aprendidas")
    }

    private fun answeringRetained(words: LearnerSnapshot.RetainedWords) {
        learner.answerRead(LearnerReadResult.Read(playedLearner(retainedWords = words)))
    }

    private companion object {
        const val LEARN_LESSON_ONE: String = "Lección 1"
    }
}
