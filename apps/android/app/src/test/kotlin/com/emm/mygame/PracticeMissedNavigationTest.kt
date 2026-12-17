package com.emm.mygame

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.mygame.core.designsystem.control.INK_PILL
import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewChoice
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.model.placement.ChoiceId
import kotlin.time.Duration.Companion.hours
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PracticeMissedNavigationTest : SignedInScreenFixture() {

    private val school: LearnerSnapshot.WordReading =
        learnerWordOf(word = "school", gloss = "escuela", frame = "The kids walk to school.")

    private val schoolRecognition: DueReview.Recognition = DueReview.Recognition(
        wordId = school.id,
        lesson = firstLesson,
        dueAt = readAt,
        word = "school",
        frame = listOf(FrameSpan(text = "The kids walk to school.", support = null)),
        choices = listOf(
            ReviewChoice(id = ChoiceId("0a1b2c3d"), gloss = "dinero"),
            ReviewChoice(id = ChoiceId("4e5f6a7b"), gloss = "escuela"),
        ),
    )

    private val missedSchool: ReviewAnswerResult = ReviewAnswerResult.Answered(
        ReviewVerdict.Wrong(word = "school", gloss = "escuela", dueAt = readAt + 1.hours),
    )

    private val sentSchool: LearnerWordsResult = LearnerWordsResult.Read(
        LearnerWords(
            words = listOf(
                LearnerWords.Word(
                    id = school.id,
                    standing = null,
                    word = "school",
                    meaning = LearnerWords.Meaning("escuela", WordSupport.Language.Spanish),
                    sentence = school.frame,
                ),
            ),
            toWorkOn = emptyList(),
            toWorkOnKeptCount = 0,
            learnedLast = emptyList(),
            keptCounts = LearnerWords.KeptCounts(recall = 0, hold = 0, retained = 0),
        ),
    )

    private fun wayOn(label: String): SemanticsMatcher = hasTestTag(INK_PILL) and hasText(label)

    private fun tap(matcher: SemanticsMatcher) {
        waitFor(matcher)
        composeRule.onNode(matcher).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun endOnSchoolMissed(reviews: Destination) {
        learning.answerRead(ReviewsReadResult.Read(DueReviews(listOf(schoolRecognition), emptyList(), null, readAt)))
        learning.answerReview(missedSchool)
        learning.answerRead(
            ReviewsReadResult.Read(DueReviews(emptyList(), emptyList(), nextDueAt = readAt + 1.hours, readAt)),
        )
        repeat(END_AND_PRACTICE) { learnerWords.answerWords(sentSchool) }
        showing(Destination.Home, reviews)
        tap(hasText("dinero"))
        tap(wayOn("Comprobar"))
        tap(wayOn("Siguiente"))
    }

    private fun openPractice() {
        tap(wayOn("Practicar estas palabras"))
        composeRule.waitUntil(WAIT_MILLIS) { shownStack?.lastOrNull() is Destination.PracticeMissed }
    }

    @Test
    fun `the practice of the missed words opens above the end of the reviews`() {
        endOnSchoolMissed(Destination.Review)

        openPractice()

        assertEquals(
            listOf(Destination.Home, Destination.Review, Destination.PracticeMissed(listOf(school.id))),
            shownStack?.toList(),
        )
    }

    @Test
    fun `the last missed word goes back to the end of the reviews`() {
        endOnSchoolMissed(Destination.Review)
        openPractice()

        tap(wayOn("Ya la dije. Mostrarla"))
        tap(wayOn("Volver"))

        waitFor(hasText("Palabras que fallaste"))
        assertEquals(listOf(Destination.Home, Destination.Review), shownStack?.toList())
    }

    @Test
    fun `the practice of the missed words reads the words and sends nothing else`() {
        endOnSchoolMissed(Destination.Review)
        val readsAtTheEnd: Int = learning.readCount

        openPractice()
        waitFor(wayOn("Ya la dije. Mostrarla"))

        assertEquals(
            listOf(END_AND_PRACTICE, readsAtTheEnd, 0, 0),
            listOf(learnerWords.readCount, learning.readCount, lessonReadings.reads.size, learner.lessonStarts.size),
        )
    }

    @Test
    fun `closing the practice goes back to the end of a lesson's reviews`() {
        endOnSchoolMissed(Destination.LessonReviews(firstLesson))
        openPractice()

        tapClose()

        waitFor(hasText("Palabras que fallaste"))
        assertEquals(listOf(Destination.Home, Destination.LessonReviews(firstLesson)), shownStack?.toList())
    }

    private fun tapClose() {
        waitFor(wayOn("Ya la dije. Mostrarla"))
        composeRule.onNode(hasContentDescription("Cerrar")).performClick()
        composeRule.waitForIdle()
    }

    private companion object {
        const val END_AND_PRACTICE: Int = 2
    }
}
