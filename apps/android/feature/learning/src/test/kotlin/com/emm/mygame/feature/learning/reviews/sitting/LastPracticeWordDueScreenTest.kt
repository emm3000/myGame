package com.emm.mygame.feature.learning.reviews.sitting

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.toSize
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.designsystem.control.OUTLINED_PILL
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.ui.ChromePhase
import com.emm.mygame.core.ui.CopyLanguage
import com.emm.mygame.core.ui.ProvideCopyLanguage
import com.emm.mygame.core.ui.ScaffoldLanguage
import com.emm.mygame.feature.learning.reviews.ReviewScreen
import com.emm.mygame.feature.learning.reviews.ReviewServerView
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.coffeeRecall
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.learnerReading
import com.emm.mygame.feature.learning.reviews.lessonOf
import com.emm.mygame.feature.learning.reviews.lessonTwo
import com.emm.mygame.feature.learning.reviews.nowhere
import com.emm.mygame.feature.learning.reviews.wayOn
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class LastPracticeWordDueScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val coffeeDueAt: Instant = firstReadAt + 1.minutes

    private val everyLessonStudied: LearnerReadResult = learnerReading(lessonOf("lesson-1"), lessonOf("lesson-2"))

    private val lessonTwoLeft: LearnerReadResult = learnerReading(
        lessonOf("lesson-1"),
        lessonOf("lesson-2"),
        nextStep = LearnerNextStep.LessonToStudy(lessonTwo),
    )

    private val englishOverSpanish: CopyLanguage = CopyLanguage(ScaffoldLanguage.Spanish, ChromePhase.Both)

    private val practiceButton: SemanticsMatcher =
        hasTestTag(INK_PILL) and hasText("Practicar estas palabras", substring = true)

    private val goHomeBelow: SemanticsMatcher = hasTestTag(OUTLINED_PILL) and hasText("Ir a Inicio")

    private fun missedCoffeeWith(learner: LearnerReadResult): ReviewServerView {
        val sent: LearnerWordsResult.Read = wordsSent(sentCoffee) as LearnerWordsResult.Read
        return ReviewServerView.none
            .rated(coffeeRecall.wordId, missedCoffee)
            .learnerRead(learner)
            .wordsRead(EndAnswer.Arrived(sent.words), now = firstReadAt)
    }

    private fun drawWhilePracticed(
        server: ReviewServerView,
        language: CopyLanguage? = null,
    ): MutableState<ReviewUiState> {
        val end: MutableState<ReviewUiState> =
            mutableStateOf(server.endAt(nextDueAt = coffeeDueAt, now = firstReadAt, isReviewDue = false))
        composeRule.setContent {
            ProvideCopyLanguage(language = language) {
                MyGameTheme { ReviewScreen(state = end.value, onIntent = {}, navigation = nowhere) }
            }
        }
        composeRule.onNode(practiceButton).assertExists()
        return end
    }

    private fun drawOnceDue(server: ReviewServerView, end: MutableState<ReviewUiState>) {
        composeRule.runOnIdle {
            end.value = server.endAt(nextDueAt = coffeeDueAt, now = coffeeDueAt, isReviewDue = true)
        }
        composeRule.waitForIdle()
    }

    private fun boundsOf(button: SemanticsMatcher): Rect {
        val drawn: SemanticsNode = composeRule.onNode(button).fetchSemanticsNode()
        return Rect(offset = drawn.positionInRoot, size = drawn.size.toSize())
    }

    private fun boundsOfGoHome(): Rect = boundsOf(hasText("Ir a Inicio", substring = true))

    @Test
    fun `with every lesson studied, Go home does not move when the last word to practice comes due`() {
        val server: ReviewServerView = missedCoffeeWith(everyLessonStudied)
        val end: MutableState<ReviewUiState> = drawWhilePracticed(server)
        val whilePracticed: Rect = boundsOfGoHome()

        drawOnceDue(server, end)

        assertEquals(whilePracticed, boundsOfGoHome())
    }

    @Test
    fun `with every lesson studied, the last word to practice coming due fills Start the reviews over Go home`() {
        val server: ReviewServerView = missedCoffeeWith(everyLessonStudied)

        drawOnceDue(server, drawWhilePracticed(server))

        composeRule.onNode(goHomeBelow).assertExists()
        composeRule.onNode(wayOn("Empezar los repasos")).assertExists()
        composeRule.onAllNodesWithTag(INK_PILL).assertCountEquals(1)
    }

    @Test
    fun `with the learner unread, Go home does not move when the last word to practice comes due`() {
        val server: ReviewServerView = missedCoffeeWith(LearnerReadResult.Unreachable)
        val end: MutableState<ReviewUiState> = drawWhilePracticed(server)
        val whilePracticed: Rect = boundsOfGoHome()

        drawOnceDue(server, end)

        assertEquals(whilePracticed, boundsOfGoHome())
    }

    @Test
    fun `with a lesson left, Go home does not move when the last word to practice comes due`() {
        val server: ReviewServerView = missedCoffeeWith(lessonTwoLeft)
        val end: MutableState<ReviewUiState> = drawWhilePracticed(server)
        val whilePracticed: Rect = boundsOfGoHome()

        drawOnceDue(server, end)

        assertEquals(whilePracticed, boundsOfGoHome())
        composeRule.onNode(hasText("Estudiar la lección 2")).assertExists()
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `with every lesson studied, Go home stays still at font scale 2 in two languages`() {
        val server: ReviewServerView = missedCoffeeWith(everyLessonStudied)
        val end: MutableState<ReviewUiState> = drawWhilePracticed(server, englishOverSpanish)
        val whilePracticed: Rect = boundsOfGoHome()

        drawOnceDue(server, end)

        assertEquals(whilePracticed, boundsOfGoHome())
    }

    @Test
    @Config(qualifiers = "+w360dp-h640dp", fontScale = 2.0f)
    fun `with a lesson left, Go home stays still at font scale 2 in two languages`() {
        val server: ReviewServerView = missedCoffeeWith(lessonTwoLeft)
        val end: MutableState<ReviewUiState> = drawWhilePracticed(server, englishOverSpanish)
        val whilePracticed: Rect = boundsOfGoHome()

        drawOnceDue(server, end)

        assertEquals(whilePracticed, boundsOfGoHome())
    }
}
