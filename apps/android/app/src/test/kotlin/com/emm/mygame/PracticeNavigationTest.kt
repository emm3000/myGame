package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.testing.reviewsStepOf
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PracticeNavigationTest : SignedInScreenFixture() {

    private val home: LearnerSnapshot.WordReading =
        learnerWordOf(word = "home", gloss = "hogar", frame = "This is my home.")

    private val water: LearnerSnapshot.WordReading =
        learnerWordOf(word = "water", gloss = "agua", frame = "I drink water.")

    private val practice: SemanticsMatcher = hasText("Practicar estas palabras") and hasClickAction()

    private fun wordsOf(vararg toWorkOn: LearnerSnapshot.WordReading): LearnerWordsResult {
        val words: List<LearnerWords.Word> = toWorkOn.map { reading: LearnerSnapshot.WordReading ->
            LearnerWords.Word(
                id = reading.id,
                standing = LearnerSnapshot.WordStanding.Recall,
                word = reading.word,
                meaning = LearnerWords.Meaning(reading.support?.text.orEmpty(), WordSupport.Language.Spanish),
                sentence = reading.frame,
            )
        }
        return LearnerWordsResult.Read(
            LearnerWords(
                words = words,
                toWorkOn = words.map { word -> LearnerWords.WordToWorkOn(word, missedCount = 2, reviewCount = 4) },
                toWorkOnKeptCount = 0,
                learnedLast = emptyList(),
                keptCounts = LearnerWords.KeptCounts(recall = 0, hold = 0, retained = 0),
            ),
        )
    }

    private fun showReview() {
        showing(
            Destination.Home,
            Destination.ReviewTab,
            learnerRead = learnerOf(
                readAt,
                lessons = listOf(learnerLessonOf(LessonId("lesson-1"))),
                nextStep = reviewsStepOf(count = 3),
            ),
        )
        waitFor(practice)
    }

    private fun openPractice() {
        composeRule.onNode(practice).performScrollTo().performClick()
        composeRule.waitUntil(WAIT_MILLIS) { shownStack?.lastOrNull() == Destination.Practice }
    }

    private fun tapWayOn(label: String) {
        val wayOn: SemanticsMatcher = hasTestTag(INK_PILL) and hasText(label)
        waitFor(wayOn)
        composeRule.onNode(wayOn).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `the practice takes its words from a read made as it opens, not from the list on the screen`() {
        learnerWords.answerWords(wordsOf(home))
        showReview()
        learnerWords.answerWords(wordsOf(water))

        openPractice()
        tapWayOn("Ya la dije. Mostrarla")

        waitFor(hasText("I drink water."))
        assertEquals(
            listOf(Destination.Home, Destination.ReviewTab, Destination.Practice),
            shownStack?.toList(),
        )
    }

    @Test
    fun `closing the practice returns to Review`() {
        repeat(LIST_AND_PRACTICE) { learnerWords.answerWords(wordsOf(home)) }
        showReview()
        openPractice()

        waitFor(hasContentDescription("Cerrar"))
        composeRule.onNode(hasContentDescription("Cerrar")).performClick()

        waitFor(practice)
        assertEquals(listOf(Destination.Home, Destination.ReviewTab), shownStack?.toList())
    }

    @Test
    fun `the last sentence of the practice returns to Review`() {
        repeat(LIST_AND_PRACTICE) { learnerWords.answerWords(wordsOf(home)) }
        showReview()
        openPractice()

        tapWayOn("Ya la dije. Mostrarla")
        composeRule.onNode(hasTestTag(INK_PILL)).performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(Destination.Home, Destination.ReviewTab), shownStack?.toList())
    }

    @Test
    fun `the practice walked to its end deals no review and reads no lesson`() {
        repeat(LIST_AND_PRACTICE) { learnerWords.answerWords(wordsOf(home)) }
        showReview()
        openPractice()

        tapWayOn("Ya la dije. Mostrarla")
        tapWayOn("Volver")

        assertEquals(
            listOf(0, 0, 0),
            listOf(learning.readCount, lessonReadings.reads.size, learner.lessonStarts.size),
        )
    }

    private companion object {
        const val LIST_AND_PRACTICE: Int = 2
    }
}
