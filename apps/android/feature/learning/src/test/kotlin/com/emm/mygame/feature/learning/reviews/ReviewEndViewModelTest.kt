package com.emm.mygame.feature.learning.reviews

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot.WordStanding
import com.emm.mygame.core.model.learning.overview.PathCounts
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ReviewEndViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val heldStandings: List<WordStanding> =
        listOf(WordStanding.Recognize, WordStanding.NotStarted, WordStanding.Hold)

    private val unreadStandings: List<WordStanding> = listOf(WordStanding.NotStarted, WordStanding.NotStarted)

    private val twoLessons: LearnerReadResult =
        learnerReading(lessonOf("lesson-1", heldStandings), lessonOf("lesson-2", unreadStandings))

    private val wrongHome: ReviewAnswerResult = ReviewAnswerResult.Answered(
        ReviewVerdict.Wrong(word = "home", gloss = "casa", dueAt = firstReadAt + 1.minutes),
    )

    @Test
    fun `sends the player to the words when a lesson finishes during the reviews`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(twoLessons)
        learning.answerRead(dueNow(homeRecall))
        learning.answerRead(dueReading(listOf(coffeeRecall), readFirst = listOf(lessonTwo)))

        assertEquals(ReviewUiState.LessonReady(lesson = lessonTwo, number = 2), nextAfterOneAnswer(learning, learner))
    }

    @Test
    fun `stops with no lesson number while the learner is unread`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        learning.answerRead(dueNow(homeRecall))
        learning.answerRead(dueReading(listOf(coffeeRecall), readFirst = listOf(lessonTwo)))

        assertEquals(
            ReviewUiState.LessonReady(lesson = lessonTwo, number = null),
            nextAfterOneAnswer(learning, FakeLearnerRepository()),
        )
    }

    @Test
    fun `stops with no lesson number when the learner read does not name the lesson`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(learnerReading(lessonOf("lesson-1", heldStandings)))
        learning.answerRead(dueNow(homeRecall))
        learning.answerRead(dueReading(listOf(coffeeRecall), readFirst = listOf(lessonTwo)))

        assertEquals(
            ReviewUiState.LessonReady(lesson = lessonTwo, number = null),
            nextAfterOneAnswer(learning, learner),
        )
    }

    @Test
    fun `names the finished lesson once the learner is read`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learning.answerRead(dueNow(homeRecall))
        learning.answerRead(dueReading(listOf(coffeeRecall), readFirst = listOf(lessonTwo)))
        val viewModel: ReviewViewModel = answeredOnce(learning, learner)

        learner.answerRead(twoLessons)
        runCurrent()

        assertEquals(ReviewUiState.LessonReady(lesson = lessonTwo, number = 2), viewModel.state.value)
    }

    @Test
    fun `a round that ends at a finished lesson reads the learner once there`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(twoLessons)
        learning.answerRead(dueNow(homeRecall))
        learning.answerRead(dueReading(listOf(coffeeRecall), readFirst = listOf(lessonTwo)))

        nextAfterOneAnswer(learning, learner)

        assertEquals(2, learner.readCount)
    }

    @Test
    fun `reviews the earlier cards before it stops at a finished lesson`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        learning.answerRead(dueNow(homeRecall, schoolRecognition))
        learning.answerRead(dueReading(listOf(schoolRecognition, coffeeRecall), readFirst = listOf(lessonTwo)))

        val next: ReviewUiState = nextAfterOneAnswer(learning, FakeLearnerRepository())

        assertEquals(schoolRecognition.wordId, (next as ReviewUiState.Reviewing).card.wordId)
    }

    @Test
    fun `never sends back a player who walked the words`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueReading(listOf(coffeeRecall), readFirst = listOf(lessonTwo)))

        viewModel.state.test {
            assertEquals(coffeeRecall.wordId, awaitReviewing().card.wordId)
        }
    }

    @Test
    fun `the review end draws nothing due once while it waits for the next review`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(nothingDueUntil(firstReadAt + 9.minutes))

        viewModel.state.test {
            assertEquals(firstReadAt + 9.minutes, (awaitItem() as ReviewUiState.NothingDue).dueAt)
            advanceTimeBy(9.minutes - 1.seconds)
            expectNoEvents()
            assertEquals(1, learning.readCount)
            learning.answerRead(dueNow(schoolRecognition))
            advanceTimeBy(1.seconds)
            runCurrent()
            assertEquals(schoolRecognition.wordId, awaitReviewing().card.wordId)
            assertEquals(2, learning.readCount)
        }
    }

    @Test
    fun `shows the school path at the review's end`() = runTest {
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(twoLessons)

        assertEquals(
            ReviewUiState.LessonPath(
                number = 1,
                counts = PathCounts(held = 2, read = 1, reviewed = 1, learned = 0),
            ),
            pathAtTheEnd(learner),
        )
    }

    @Test
    fun `shows the school path once the learner is read`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        val viewModel: ReviewViewModel = openReview(learning, learner = learner)
        learning.answerRead(nothingDueUntil(firstReadAt + 9.minutes))
        runCurrent()

        learner.answerRead(twoLessons)
        runCurrent()

        assertEquals(1, (viewModel.state.value as ReviewUiState.NothingDue).path?.number)
    }

    @Test
    fun `names the lesson of the reviewed word at the review's end`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        val reviewedStandings: List<WordStanding> = listOf(WordStanding.Hold, WordStanding.Recognize)
        learner.answerRead(
            learnerReading(lessonOf("lesson-1", heldStandings), lessonOf("lesson-2", reviewedStandings)),
        )
        learning.answerRead(dueNow(coffeeRecall))
        learning.answerRead(nothingDueUntil(firstReadAt + 9.minutes))

        val end: ReviewUiState = nextAfterOneAnswer(learning, learner)

        assertEquals(
            ReviewUiState.LessonPath(
                number = 2,
                counts = PathCounts(held = 2, read = 1, reviewed = 1, learned = 0),
            ),
            (end as ReviewUiState.NothingDue).path,
        )
    }

    @Test
    fun `names the reviewed lesson even once it is retained`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(
            learnerReading(
                lessonOf("lesson-1", heldStandings),
                lessonOf("lesson-2", heldStandings, isRetained = true),
            ),
        )
        learning.answerRead(dueNow(coffeeRecall))
        learning.answerRead(nothingDueUntil(firstReadAt + 9.minutes))

        val end: ReviewUiState = nextAfterOneAnswer(learning, learner)

        assertEquals(2, (end as ReviewUiState.NothingDue).path?.number)
    }

    @Test
    fun `shows the path of the first lesson not retained`() = runTest {
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(
            learnerReading(
                lessonOf("lesson-1", heldStandings, isRetained = true),
                lessonOf("lesson-2", heldStandings),
            ),
        )

        assertEquals(2, pathAtTheEnd(learner)?.number)
    }

    @Test
    fun `skips a lesson whose words the player holds none of`() = runTest {
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(
            learnerReading(lessonOf("lesson-1", unreadStandings), lessonOf("lesson-2", heldStandings)),
        )

        assertEquals(2, pathAtTheEnd(learner)?.number)
    }

    @Test
    fun `shows no school path once every studied lesson is retained`() = runTest {
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(learnerReading(lessonOf("lesson-1", heldStandings, isRetained = true)))

        assertNull(pathAtTheEnd(learner))
    }

    @Test
    fun `shows no school path while the learner read is unreachable`() = runTest {
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(LearnerReadResult.Unreachable)

        assertNull(pathAtTheEnd(learner))
    }

    @Test
    fun `counts the reviewed lesson's words as the answer left them`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(learnerReading(lessonOf("lesson-1"), lessonOf("lesson-2", listOf(WordStanding.Recognize))))
        learner.answerRead(learnerReading(lessonOf("lesson-1"), lessonOf("lesson-2", listOf(WordStanding.Recall))))
        learning.answerRead(dueNow(coffeeRecall))
        learning.answerRead(nothingDueUntil(firstReadAt + 9.minutes))

        val end: ReviewUiState = nextAfterOneAnswer(learning, learner)

        assertEquals(1, (end as ReviewUiState.NothingDue).path?.counts?.read)
    }

    @Test
    fun `reads the reviewed lesson's words again a minute after the round's last read is lost`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(learnerReading(lessonOf("lesson-1"), lessonOf("lesson-2", listOf(WordStanding.Recognize))))
        learner.answerRead(LearnerReadResult.Unreachable)
        learner.answerRead(learnerReading(lessonOf("lesson-1"), lessonOf("lesson-2", listOf(WordStanding.Recall))))
        learning.answerRead(dueNow(coffeeRecall))
        learning.answerRead(nothingDueUntil(firstReadAt + 9.minutes))
        val viewModel: ReviewViewModel = answeredOnce(learning, learner)

        advanceTimeBy(1.minutes + 1.seconds)

        assertEquals(1, (viewModel.state.value as ReviewUiState.NothingDue).path?.counts?.read)
    }

    private suspend fun TestScope.nextAfterOneAnswer(
        learning: FakeLearningRepository,
        learner: FakeLearnerRepository,
    ): ReviewUiState = answeredOnce(learning, learner).state.value

    private suspend fun TestScope.answeredOnce(
        learning: FakeLearningRepository,
        learner: FakeLearnerRepository,
    ): ReviewViewModel {
        val viewModel: ReviewViewModel = openReview(learning, learner = learner)
        learning.answerReview(wrongHome)
        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("house"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { step: ReviewUiState.ReviewStep -> step is ReviewUiState.ReviewStep.Wrong }
            viewModel.onIntent(ReviewIntent.NextTapped)
            cancelAndIgnoreRemainingEvents()
        }
        return viewModel
    }

    private suspend fun TestScope.pathAtTheEnd(learner: FakeLearnerRepository): ReviewUiState.LessonPath? {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning, learner = learner)
        learning.answerRead(nothingDueUntil(firstReadAt + 9.minutes))
        var end: ReviewUiState = ReviewUiState.Loading
        viewModel.state.test {
            end = expectMostRecentItem()
        }
        return (end as ReviewUiState.NothingDue).path
    }
}
