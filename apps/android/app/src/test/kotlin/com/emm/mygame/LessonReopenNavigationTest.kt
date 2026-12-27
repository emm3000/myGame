package com.emm.mygame

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.placement.ChoiceId
import com.emm.mygame.core.testing.reviewsStepOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LessonReopenNavigationTest : SignedInScreenFixture() {

    private val homeWord: LearnerSnapshot.WordReading =
        learnerWordOf(word = "home", gloss = "hogar", frame = HOME_FRAME)

    private val waterWord: LearnerSnapshot.WordReading =
        learnerWordOf(word = "water", gloss = "agua", frame = WATER_FRAME)

    private val homeRecognition: DueReview.Recognition = DueReview.Recognition(
        wordId = homeWord.id,
        lesson = firstLesson,
        dueAt = readAt,
        word = "home",
        frame = listOf(FrameSpan(text = HOME_FRAME, support = null)),
        choices = listOf(ReviewChoice(id = ChoiceId("0a1b2c3d"), gloss = "hogar")),
    )

    private fun wayOn(label: String): SemanticsMatcher =
        hasTestTag(INK_PILL).and(hasContentDescription(label, substring = true).or(hasText(label)))

    private fun neverReviewed(vararg words: LearnerSnapshot.WordReading): LearnerSnapshot = learnerOf(
        readAt,
        lessons = listOf(learnerLessonOf(firstLesson, words.toList())),
        nextStep = reviewsStepOf(count = words.size, readFirst = listOf(firstLesson)),
    )

    private fun tapWaysOn(vararg labels: String) {
        labels.forEach { label: String ->
            waitFor(wayOn(label))
            composeRule.onNode(wayOn(label)).performScrollTo().performClick()
            composeRule.waitForIdle()
        }
    }

    private fun showingTheWords() {
        showing(
            Destination.Home,
            Destination.LessonWords(firstLesson),
            learnerReads = 1,
            learnerRead = neverReviewed(homeWord, waterWord),
        )
        waitFor(hasText(HOME_FRAME))
    }

    private fun closedAndOpenedAgain(read: LearnerSnapshot): OpenedAgain {
        repeat(READS_AVAILABLE) { learner.answerRead(LearnerReadResult.Read(read)) }
        composeRule.onNode(hasContentDescription("Cerrar")).performClick()
        composeRule.waitForIdle()
        assertEquals("the lesson is still open", listOf(Destination.Home), shownStack?.toList())
        tapWaysOn("Seguir")
        waitFor(hasText(HOME_FRAME).or(hasText(WATER_FRAME)))
        return OpenedAgain(
            frames = listOf(HOME_FRAME, WATER_FRAME).filter { line: String ->
                composeRule.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty()
            },
            progress = composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
                .fetchSemanticsNode()
                .config[SemanticsProperties.ProgressBarRangeInfo]
                .current,
        )
    }

    @Test
    fun `a lesson closed at its words opens again at its words never reviewed`() {
        showingTheWords()
        tapWaysOn("Siguiente palabra")

        val opened: OpenedAgain = closedAndOpenedAgain(neverReviewed(homeWord, waterWord))

        assertEquals(OpenedAgain(listOf(HOME_FRAME), FIRST_OF_TWO_WORDS), opened)
    }

    @Test
    fun `a lesson closed at Out loud opens again at its words never reviewed`() {
        showingTheWords()
        tapWaysOn("Siguiente palabra", "Ahora dilas en voz alta", "Ya la dije. Mostrarla")

        val opened: OpenedAgain = closedAndOpenedAgain(neverReviewed(homeWord, waterWord))

        assertEquals(OpenedAgain(listOf(HOME_FRAME), FIRST_OF_TWO_WORDS), opened)
    }

    @Test
    fun `a lesson closed at its reviews opens again at its words never reviewed`() {
        learning.answerRead(ReviewsReadResult.Read(noCards.copy(due = listOf(homeRecognition))))
        showing(
            Destination.Home,
            Destination.LessonReviews(firstLesson),
            learnerReads = 1,
            learnerRead = neverReviewed(homeWord, waterWord),
        )
        waitFor(hasText("hogar"))

        val opened: OpenedAgain = closedAndOpenedAgain(neverReviewed(waterWord))

        assertEquals(OpenedAgain(listOf(WATER_FRAME), ONLY_WORD), opened)
    }

    private data class OpenedAgain(val frames: List<String>, val progress: Float)

    private companion object {
        const val HOME_FRAME: String = "This is my home."
        const val WATER_FRAME: String = "I drink water."
        const val FIRST_OF_TWO_WORDS: Float = 0.5f / 3
        const val ONLY_WORD: Float = 1f / 3
    }
}
