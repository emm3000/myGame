package com.emm.mygame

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
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.placement.ChoiceId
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
        nextStep = LearnerNextStep.Reviews(count = words.size, readFirst = listOf(firstLesson), nextLesson = null),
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
            Destination.Today,
            Destination.LessonWords(firstLesson),
            learnerReads = 1,
            learnerRead = neverReviewed(homeWord, waterWord),
        )
        waitFor(hasText(HOME_FRAME))
    }

    private fun closedAndOpenedAgain(read: LearnerSnapshot): List<String> {
        repeat(READS_AVAILABLE) { learner.answerRead(LearnerReadResult.Read(read)) }
        composeRule.onNode(hasContentDescription("Cerrar")).performClick()
        composeRule.waitForIdle()
        assertEquals("the lesson is still open", listOf(Destination.Today), shownStack?.toList())
        tapWaysOn("Leer las palabras")
        waitFor(hasText(POSITION, substring = true))
        return listOf(HOME_FRAME, WATER_FRAME, "Palabra 1 de 2", "Palabra 1 de 1").filter { line: String ->
            composeRule.onAllNodes(hasText(line)).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `a lesson closed at its words opens again at its words never reviewed`() {
        showingTheWords()
        tapWaysOn("Siguiente palabra")

        val drawn: List<String> = closedAndOpenedAgain(neverReviewed(homeWord, waterWord))

        assertEquals(listOf(HOME_FRAME, "Palabra 1 de 2"), drawn)
    }

    @Test
    fun `a lesson closed at Out loud opens again at its words never reviewed`() {
        showingTheWords()
        tapWaysOn("Siguiente palabra", "Ahora dilas en voz alta", "Ya la dije. Mostrarla")

        val drawn: List<String> = closedAndOpenedAgain(neverReviewed(homeWord, waterWord))

        assertEquals(listOf(HOME_FRAME, "Palabra 1 de 2"), drawn)
    }

    @Test
    fun `a lesson closed at its reviews opens again at its words never reviewed`() {
        learning.answerRead(ReviewsReadResult.Read(noCards.copy(due = listOf(homeRecognition))))
        showing(
            Destination.Today,
            Destination.LessonReviews(firstLesson),
            learnerReads = 1,
            learnerRead = neverReviewed(homeWord, waterWord),
        )
        waitFor(hasText("hogar"))

        val drawn: List<String> = closedAndOpenedAgain(neverReviewed(waterWord))

        assertEquals(listOf(WATER_FRAME, "Palabra 1 de 1"), drawn)
    }

    private companion object {
        const val HOME_FRAME: String = "This is my home."
        const val WATER_FRAME: String = "I drink water."
        const val POSITION: String = "Palabra 1"
    }
}
