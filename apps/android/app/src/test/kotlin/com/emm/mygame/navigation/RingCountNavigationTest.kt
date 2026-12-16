package com.emm.mygame.navigation

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.rememberNavBackStack
import com.emm.mygame.Destination
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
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
        signedInOnMe(learnerRead = playedLearner(retainedWords = null))

        composeRule.onAllNodes(ringLine).assertCountEquals(0)
    }

    @Test
    fun `shows the retained words in the ring`() {
        signedInOnMe(learnerRead = playedLearner(retainedWords = threeOfFive))

        ring(THREE_OF_FIVE).assertIsDisplayed()
    }

    @Test
    fun `reads the count to TalkBack once`() {
        signedInOnMe(learnerRead = playedLearner(retainedWords = threeOfFive))

        composeRule.onAllNodesWithText(THREE_OF_FIVE).assertCountEquals(1)
    }

    @Test
    fun `names a lesson of one word in the singular`() {
        signedInOnMe(learnerRead = playedLearner(retainedWords = LearnerSnapshot.RetainedWords(count = 0, total = 1)))

        ring("0 de 1 palabra aprendida").assertIsDisplayed()
    }

    @Test
    fun `leaves the learner read to Learn, which reads the learner`() {
        signedInOnMe(learnerRead = playedLearner(retainedWords = threeOfFive))
        composeRule.waitForIdle()
        val readsOnMe: Int = learner.readCount

        tab("Aprender").performClick()
        waitForLine(LEARN_LESSON_ONE)

        assertEquals(readsOnMe + 1, learner.readCount)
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
