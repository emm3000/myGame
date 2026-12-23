package com.emm.mygame.feature.learning.reviews.sitting

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.reviewsStepOf
import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewEffect
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import com.emm.mygame.feature.learning.reviews.coffeeRecall
import com.emm.mygame.feature.learning.reviews.dueNow
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.homeRecall
import com.emm.mygame.feature.learning.reviews.learnerReading
import com.emm.mygame.feature.learning.reviews.lessonOf
import com.emm.mygame.feature.learning.reviews.lessonTwo
import com.emm.mygame.feature.learning.reviews.nothingDueUntil
import com.emm.mygame.feature.learning.reviews.openReview
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class EndNextStepViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()

    private val toStudyTwo: LearnerReadResult = learnerAt(LearnerNextStep.LessonToStudy(lessonTwo))

    private val studyTwo: ReviewUiState.EndWayOn.StudyLesson =
        ReviewUiState.EndWayOn.StudyLesson(lessonTwo, number = 2, start = ReviewUiState.LessonStart.Idle)

    private fun learnerAt(step: LearnerNextStep): LearnerReadResult =
        learnerReading(lessonOf("lesson-1"), lessonOf("lesson-2"), nextStep = step)

    private fun TestScope.ended(dealt: DealtReviews = DealtReviews.AllDue): ReviewViewModel {
        learning.answerRead(dueNow(homeRecall))
        val viewModel: ReviewViewModel = openReview(learning, learner = learner, dealt = dealt, words = words)
        answer(learning, viewModel, hadHome, reread = nothingDueUntil(firstReadAt + 9.minutes))
        return viewModel
    }

    private fun TestScope.endedBefore(
        step: LearnerNextStep,
        dealt: DealtReviews = DealtReviews.AllDue,
    ): ReviewViewModel {
        learner.answerRead(learnerAt(LearnerNextStep.CaughtUp(text = null)))
        learner.answerRead(learnerAt(step))
        return ended(dealt)
    }

    @Test
    fun `with nothing left to practice, the way on is the lesson to study`() = runTest {
        val viewModel: ReviewViewModel = endedBefore(LearnerNextStep.LessonToStudy(lessonTwo))

        assertEquals(studyTwo, viewModel.end().wayOn)
    }

    @Test
    fun `with nothing left to practice, the way on is the reviews that are due`() = runTest {
        val viewModel: ReviewViewModel = endedBefore(reviewsStepOf(count = 3))

        assertEquals(ReviewUiState.EndWayOn.StartReviews, viewModel.end().wayOn)
    }

    @Test
    fun `with nothing left to practice, the way on is the lesson whose words are read first`() = runTest {
        val viewModel: ReviewViewModel = endedBefore(reviewsStepOf(count = 3, readFirst = listOf(lessonTwo)))

        assertEquals(ReviewUiState.EndWayOn.GoOn(lessonTwo), viewModel.end().wayOn)
    }

    @Test
    fun `with nothing left to practice and nothing to study, Go home stands alone`() = runTest {
        val viewModel: ReviewViewModel = endedBefore(LearnerNextStep.CaughtUp(text = null))

        assertEquals(ReviewUiState.EndWayOn.Home, viewModel.end().wayOn)
    }

    @Test
    fun `a word that comes due while the end is open leaves the next step in its place`() = runTest {
        val viewModel: ReviewViewModel = endedBefore(LearnerNextStep.LessonToStudy(lessonTwo))
        learning.answerRead(dueNow(homeRecall))

        advanceTimeBy(9.minutes + 1.seconds)

        assertEquals(studyTwo to true, viewModel.end().wayOn to viewModel.end().isReviewDue)
    }

    @Test
    fun `a lesson's third part leads to the next step too`() = runTest {
        val lessonOne: DealtReviews = DealtReviews.OfLesson(LessonId("lesson-1"))

        val viewModel: ReviewViewModel = endedBefore(reviewsStepOf(count = 3), dealt = lessonOne)

        assertEquals(ReviewUiState.EndWayOn.StartReviews, viewModel.end().wayOn)
    }

    @Test
    fun `the reviews opened with none due lead to the next step`() = runTest {
        learner.answerRead(toStudyTwo)
        learning.answerRead(nothingDueUntil(firstReadAt + 9.minutes))

        val viewModel: ReviewViewModel = openReview(learning, learner = learner, words = words)
        runCurrent()

        assertEquals(studyTwo, viewModel.end().wayOn)
    }

    @Test
    fun `with every missed word kept back, the way on is the next step`() = runTest {
        words.answerWords(wordsSent())

        assertEquals(studyTwo, endedOnAMissedCoffee().end().wayOn)
    }

    @Test
    fun `with every missed word due again, the way on waits for no read of the words`() = runTest {
        val viewModel: ReviewViewModel = endedOnAMissedCoffee()
        val whileNotDue: ReviewUiState.EndWayOn = viewModel.end().wayOn

        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(ReviewUiState.EndWayOn.Reading to studyTwo, whileNotDue to viewModel.end().wayOn)
    }

    @Test
    fun `when GET words fails, the way on is the next step`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)

        assertEquals(studyTwo, endedOnAMissedCoffee().end().wayOn)
    }

    @Test
    fun `the next step of the learner read as the sitting opened is never offered`() = runTest {
        learner.answerRead(toStudyTwo)

        assertEquals(ReviewUiState.EndWayOn.Reading, ended().end().wayOn)
    }

    @Test
    fun `when the learner read fails, Go home stands alone at once`() = runTest {
        learner.answerRead(toStudyTwo)
        learner.answerRead(LearnerReadResult.Unreachable)

        assertEquals(ReviewUiState.EndWayOn.Home, ended().end().wayOn)
    }

    @Test
    fun `the learner read a minute after a failed one brings the next step`() = runTest {
        learner.answerRead(toStudyTwo)
        learner.answerRead(LearnerReadResult.Unreachable)
        val viewModel: ReviewViewModel = ended()
        learner.answerRead(toStudyTwo)

        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(studyTwo, viewModel.end().wayOn)
    }

    @Test
    fun `Start the reviews as the way on opens a new sitting`() = runTest {
        val viewModel: ReviewViewModel = endedBefore(reviewsStepOf(count = 1))
        learning.answerRead(dueNow(coffeeRecall))

        viewModel.onIntent(ReviewIntent.StartTapped)
        runCurrent()

        assertEquals(coffeeRecall.wordId, (viewModel.state.value as ReviewUiState.Reviewing).card.wordId)
    }

    @Test
    fun `studying the next lesson starts it, then opens it`() = runTest {
        val viewModel: ReviewViewModel = endedBefore(LearnerNextStep.LessonToStudy(lessonTwo))
        learner.answerStart(LessonStartResult.Started((toStudyTwo as LearnerReadResult.Read).learner))

        viewModel.effects.test {
            viewModel.onIntent(ReviewIntent.StudyTapped)

            assertEquals(ReviewEffect.LessonStarted(lessonTwo), awaitItem())
        }
    }

    @Test
    fun `a lesson that starts after a new sitting opened does not open in its place`() = runTest {
        val viewModel: ReviewViewModel = endedBefore(LearnerNextStep.LessonToStudy(lessonTwo))
        learning.answerRead(dueNow(coffeeRecall))
        advanceTimeBy(9.minutes + 1.seconds)

        viewModel.effects.test {
            viewModel.onIntent(ReviewIntent.StudyTapped)
            learning.answerRead(dueNow(coffeeRecall))
            viewModel.onIntent(ReviewIntent.StartTapped)
            learner.answerStart(LessonStartResult.Started((toStudyTwo as LearnerReadResult.Read).learner))
            runCurrent()

            expectNoEvents()
        }
        assertEquals(coffeeRecall.wordId, (viewModel.state.value as ReviewUiState.Reviewing).card.wordId)
    }

    @Test
    fun `a second tap starts no second lesson while the first is on its way`() = runTest {
        val viewModel: ReviewViewModel = endedBefore(LearnerNextStep.LessonToStudy(lessonTwo))

        repeat(2) { viewModel.onIntent(ReviewIntent.StudyTapped) }
        runCurrent()

        assertEquals(listOf(lessonTwo), learner.lessonStarts)
        assertEquals(studyTwo.copy(start = ReviewUiState.LessonStart.Waiting), viewModel.end().wayOn)
    }

    @Test
    fun `a lesson the server does not start stays the way on, with the reason`() = runTest {
        val viewModel: ReviewViewModel = endedBefore(LearnerNextStep.LessonToStudy(lessonTwo))
        val reasons: List<ReviewUiState.LessonStart> = listOf(
            LessonStartResult.LessonNotFound,
            LessonStartResult.LessonAlreadyStudied,
            LessonStartResult.Unreachable,
        ).map { answer: LessonStartResult ->
            learner.answerStart(answer)
            viewModel.onIntent(ReviewIntent.StudyTapped)
            runCurrent()
            (viewModel.end().wayOn as ReviewUiState.EndWayOn.StudyLesson).start
        }

        assertEquals(
            listOf(
                ReviewUiState.LessonStart.LessonNotFound,
                ReviewUiState.LessonStart.LessonAlreadyStudied,
                ReviewUiState.LessonStart.Unreachable,
            ),
            reasons,
        )
    }

    @Test
    fun `with every lesson studied, the last word to practice coming due makes the reviews the way on`() = runTest {
        words.answerWords(wordsSent(sentCoffee))
        val viewModel: ReviewViewModel = endedOnAMissedCoffee(learnerAt(LearnerNextStep.CaughtUp(text = null)))
        val whileNotDue: ReviewUiState.EndWayOn = viewModel.end().wayOn

        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(
            ReviewUiState.EndWayOn.Practice(listOf(coffeeRecall.wordId)) to ReviewUiState.EndWayOn.StartReviews,
            whileNotDue to viewModel.end().wayOn,
        )
    }

    @Test
    fun `the reviews stay the way on when the words read after the last one came due fail`() = runTest {
        words.answerWords(wordsSent(sentCoffee))
        val viewModel: ReviewViewModel = endedOnAMissedCoffee(learnerAt(LearnerNextStep.CaughtUp(text = null)))
        words.answerWords(LearnerWordsResult.Unreachable)

        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(ReviewUiState.EndWayOn.StartReviews, viewModel.end().wayOn)
    }

    @Test
    fun `the last word to practice coming due makes the reviews the way on while another is kept back`() = runTest {
        repeat(OPENED_AND_ENDED) { learner.answerRead(learnerAt(LearnerNextStep.CaughtUp(text = null))) }
        words.answerWords(wordsSent(sentCoffee))
        learning.answerRead(dueNow(homeRecall, coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning, learner = learner, words = words)
        val homeKeptBack: ReviewVerdict =
            ReviewVerdict.Wrong(word = "home", gloss = "casa", dueAt = firstReadAt + 20.minutes)
        answer(learning, viewModel, homeKeptBack, reread = dueNow(coffeeRecall))
        answer(learning, viewModel, missedCoffee, reread = nothingDueUntil(firstReadAt + 9.minutes))

        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(ReviewUiState.EndWayOn.StartReviews, viewModel.end().wayOn)
    }

    @Test
    fun `a missed word that was kept back leaves Go home in its place when it comes due`() = runTest {
        words.answerWords(wordsSent())
        val viewModel: ReviewViewModel = endedOnAMissedCoffee(learnerAt(LearnerNextStep.CaughtUp(text = null)))

        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(ReviewUiState.EndWayOn.Home, viewModel.end().wayOn)
    }

    @Test
    fun `a missed word whose read failed leaves Go home in its place when it comes due`() = runTest {
        words.answerWords(LearnerWordsResult.Unreachable)
        val viewModel: ReviewViewModel = endedOnAMissedCoffee(learnerAt(LearnerNextStep.CaughtUp(text = null)))
        words.answerWords(wordsSent())

        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(ReviewUiState.EndWayOn.Home, viewModel.end().wayOn)
    }

    @Test
    fun `an offered word whose read fails on return leaves Go home as the way on, also once it is due`() = runTest {
        words.answerWords(wordsSent(sentCoffee))
        val viewModel: ReviewViewModel = endedOnAMissedCoffee(learnerAt(LearnerNextStep.CaughtUp(text = null)))
        viewModel.onIntent(ReviewIntent.ScreenHidden)
        words.answerWords(LearnerWordsResult.Unreachable)

        viewModel.onIntent(ReviewIntent.ScreenShown)
        runCurrent()
        val onReturn: ReviewUiState.EndWayOn = viewModel.end().wayOn
        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(
            ReviewUiState.EndWayOn.Home to ReviewUiState.EndWayOn.Home,
            onReturn to viewModel.end().wayOn,
        )
    }

    private fun TestScope.endedOnAMissedCoffee(learnerSent: LearnerReadResult = toStudyTwo): ReviewViewModel {
        repeat(OPENED_AND_ENDED) { learner.answerRead(learnerSent) }
        learning.answerRead(dueNow(coffeeRecall))
        val viewModel: ReviewViewModel = openReview(learning, learner = learner, words = words)
        answer(learning, viewModel, missedCoffee, reread = nothingDueUntil(firstReadAt + 9.minutes))
        return viewModel
    }

    private companion object {
        const val OPENED_AND_ENDED: Int = 2
    }
}
