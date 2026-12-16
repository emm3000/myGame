package com.emm.mygame.feature.learning.reviews

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.RetainedLesson
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewHint
import com.emm.mygame.core.model.learning.ReviewHintResult
import com.emm.mygame.core.model.learning.ReviewHintWord
import com.emm.mygame.core.model.learning.ReviewRefusal
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ReviewViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    @Test
    fun `draws loading until the read answers`() = runTest {
        val viewModel: ReviewViewModel = openReview(FakeLearningRepository())

        viewModel.state.test {
            assertEquals(ReviewUiState.Loading, awaitItem())
        }
    }

    @Test
    fun `reads the due reviews from the player's reviews`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(schoolRecognition))

        viewModel.state.test {
            assertEquals(schoolRecognition.wordId, awaitReviewing().card.wordId)
        }
        assertEquals(1, learning.readCount)
    }

    @Test
    fun `draws the failed read`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(ReviewsReadResult.Unreachable)

        viewModel.state.test {
            assertEquals(ReviewUiState.Failed, expectMostRecentItem())
        }
    }

    @Test
    fun `reads again on retry after a failed read`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(ReviewsReadResult.Unreachable)
        learning.answerRead(dueNow(schoolRecognition))

        viewModel.state.test {
            assertEquals(ReviewUiState.Failed, expectMostRecentItem())
            viewModel.onIntent(ReviewIntent.RetryTapped)
            awaitReviewing()
        }
        assertEquals(2, learning.readCount)
    }

    @Test
    fun `draws no card before lesson 1 enters its words`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow())

        viewModel.state.test {
            assertEquals(ReviewUiState.NoCards, expectMostRecentItem())
        }
    }

    @Test
    fun `draws nothing due with the next due instant projected with the read's gap`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val skewedDevice: Instant = firstReadAt - 30.seconds
        val viewModel: ReviewViewModel = openReview(learning, deviceNow = skewedDevice)
        learning.answerRead(nothingDueUntil(firstReadAt + 9.minutes))

        viewModel.state.test {
            assertEquals(
                ReviewUiState.NothingDue(dueAt = skewedDevice + 9.minutes, isReviewDue = false, sitting = null),
                expectMostRecentItem(),
            )
        }
    }

    @Test
    fun `reads again when the next review falls due`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(nothingDueUntil(firstReadAt + 2.seconds))
        learning.answerRead(dueNow(schoolRecognition))

        advanceTimeBy(2.seconds)
        runCurrent()

        assertTrue((viewModel.state.value as ReviewUiState.NothingDue).isReviewDue)
        assertEquals(2, learning.readCount)
    }

    @Test
    fun `draws only the cards the api answers as due`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall, schoolRecognition))

        viewModel.state.test {
            assertEquals(
                ReviewUiState.Reviewing(
                    walked = 0,
                    dueCount = 2,
                    card = ReviewUiState.ReviewCard.Recall(
                        wordId = homeRecall.wordId,
                        gloss = "casa",
                        gappedFrame = plainFrame("She goes ___ at six."),
                        typed = "",
                        hint = null,
                        openSpan = null,
                    ),
                    step = ReviewUiState.ReviewStep.Answering,
                    isDealtFromStack = false,
                ),
                awaitReviewing(),
            )
        }
    }

    @Test
    fun `a correct answer that retains a lesson shows that lesson and its words`() = runTest {
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(learnerReading(lessonOf("lesson-1"), lessonOf("lesson-2")))

        assertEquals(
            ReviewUiState.RetainedLesson(number = 2, words = listOf("coffee", "lunch")),
            retainedLessonAfter(correctCoffee(retained = retainedLessonTwo), learner),
        )
    }

    @Test
    fun `a verdict with no retained lesson shows no lesson line`() = runTest {
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        learner.answerRead(learnerReading(lessonOf("lesson-1"), lessonOf("lesson-2")))

        assertNull(retainedLessonAfter(correctCoffee(retained = null), learner))
    }

    @Test
    fun `a retained lesson carries no number while the learner is unread`() = runTest {
        assertEquals(
            ReviewUiState.RetainedLesson(number = null, words = listOf("coffee", "lunch")),
            retainedLessonAfter(correctCoffee(retained = retainedLessonTwo), FakeLearnerRepository()),
        )
    }

    @Test
    fun `a round reads the learner when it opens and when it ends, not after each answer`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        val viewModel: ReviewViewModel = openReview(learning, learner = learner)
        learning.answerRead(dueNow(homeRecall, coffeeRecall))
        runCurrent()
        val readsAtOpening: Int = learner.readCount
        answerRecall(learning, viewModel, correctHome(), reread = dueNow(coffeeRecall))
        val readsMidRound: Int = learner.readCount
        viewModel.onIntent(ReviewIntent.NextTapped)

        answerRecall(learning, viewModel, correctHome(), reread = nothingDueUntil(firstReadAt + 9.minutes))
        viewModel.onIntent(ReviewIntent.NextTapped)
        runCurrent()

        assertTrue("the round goes on", viewModel.state.value is ReviewUiState.NothingDue)
        assertEquals(listOf(1, 1, 2), listOf(readsAtOpening, readsMidRound, learner.readCount))
    }

    @Test
    fun `the answer that retains a lesson reads the learner`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        val viewModel: ReviewViewModel = openReview(learning, learner = learner)
        learning.answerRead(dueNow(coffeeRecall, homeRecall))
        runCurrent()

        answerRecall(learning, viewModel, correctCoffee(retained = retainedLessonTwo), reread = dueNow(homeRecall))

        assertEquals(2, learner.readCount)
    }

    private fun TestScope.answerRecall(
        learning: FakeLearningRepository,
        viewModel: ReviewViewModel,
        verdict: ReviewVerdict,
        reread: ReviewsReadResult,
    ) {
        learning.answerReview(ReviewAnswerResult.Answered(verdict))
        learning.answerRead(reread)
        viewModel.onIntent(ReviewIntent.AnswerChanged("typed"))
        viewModel.onIntent(ReviewIntent.CheckTapped)
        runCurrent()
    }

    private fun correctCoffee(retained: RetainedLesson?): ReviewVerdict = ReviewVerdict.Correct(
        word = "coffee",
        gloss = "café",
        dueAt = firstReadAt + 10.minutes,
        retainedLesson = retained,
    )

    private fun TestScope.retainedLessonAfter(
        verdict: ReviewVerdict,
        learner: FakeLearnerRepository,
    ): ReviewUiState.RetainedLesson? {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning, learner = learner)
        learning.answerRead(dueNow(coffeeRecall))
        learning.answerReview(ReviewAnswerResult.Answered(verdict))
        learning.answerRead(dueNow())
        runCurrent()
        viewModel.onIntent(ReviewIntent.AnswerChanged("coffee"))
        viewModel.onIntent(ReviewIntent.CheckTapped)
        runCurrent()
        val rated: ReviewUiState.Reviewing = viewModel.state.value as ReviewUiState.Reviewing
        return (rated.step as ReviewUiState.ReviewStep.Correct).retainedLesson
    }

    @Test
    fun `a rated answer asks the town status to read again`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall))
        learning.answerReview(ReviewAnswerResult.Answered(correctHome()))
        learning.answerRead(dueNow())

        viewModel.effects.test {
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)

            assertEquals(ReviewEffect.Answered, awaitItem())
        }
    }

    @Test
    fun `re-reads the reviews after an answer`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall, schoolRecognition))
        learning.answerReview(ReviewAnswerResult.Answered(correctHome()))
        learning.answerRead(dueNow(schoolRecognition))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it is ReviewUiState.ReviewStep.Correct }
        }
        assertEquals(2, learning.readCount)
    }

    @Test
    fun `draws the reviews re-read after the answer on next`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall, schoolRecognition))
        learning.answerReview(ReviewAnswerResult.Answered(correctHome()))
        learning.answerRead(dueNow(schoolRecognition))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it is ReviewUiState.ReviewStep.Correct }
            viewModel.onIntent(ReviewIntent.NextTapped)
            val next: ReviewUiState.Reviewing = awaitReviewing()
            assertEquals(1, next.dueCount)
            assertEquals(schoolRecognition.wordId, next.card.wordId)
        }
        assertEquals(2, learning.readCount)
    }

    @Test
    fun `a second next before the card is rated moves no further`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall, schoolRecognition))
        learning.answerReview(ReviewAnswerResult.Answered(correctHome()))
        learning.answerRead(dueNow(schoolRecognition))
        runCurrent()
        viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
        viewModel.onIntent(ReviewIntent.CheckTapped)
        runCurrent()

        viewModel.onIntent(ReviewIntent.NextTapped)
        viewModel.onIntent(ReviewIntent.NextTapped)
        runCurrent()

        assertEquals(1, (viewModel.state.value as? ReviewUiState.Reviewing)?.walked)
    }

    @Test
    fun `reads the reviews again on next when the re-read after the answer failed`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall, schoolRecognition))
        learning.answerReview(ReviewAnswerResult.Answered(correctHome()))
        learning.answerRead(ReviewsReadResult.Unreachable)
        learning.answerRead(dueNow(schoolRecognition))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it is ReviewUiState.ReviewStep.Correct }
            viewModel.onIntent(ReviewIntent.NextTapped)
            assertEquals(schoolRecognition.wordId, awaitReviewing().card.wordId)
        }
        assertEquals(3, learning.readCount)
    }

    @Test
    fun `asks the hint of the recall card on screen`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.HintTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Hinting }
        }
        assertEquals(listOf(homeRecall.wordId), learning.hints)
    }

    @Test
    fun `keeps the hint after a near-miss`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall))
        learning.answerHint(ReviewHintResult.Hinted(homeHint))
        learning.answerReview(ReviewAnswerResult.Answered(ReviewVerdict.NearMiss))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.HintTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Answering }
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            val nearMiss: ReviewUiState.Reviewing = awaitStep { it == ReviewUiState.ReviewStep.NearMiss }
            assertEquals(
                homeHint,
                (nearMiss.card as ReviewUiState.ReviewCard.Recall).hint,
            )
        }
    }

    @Test
    fun `keeps the refusal the api names beside the card`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall))
        learning.answerReview(ReviewAnswerResult.Refused(ReviewRefusal.WordNotHeld))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            assertEquals(
                ReviewUiState.ReviewStep.Refused(ReviewRefusal.WordNotHeld),
                awaitStep { it is ReviewUiState.ReviewStep.Refused }.step,
            )
        }
    }

    @Test
    fun `draws the next due card when the api answers the card is not due`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall, schoolRecognition))
        learning.answerReview(ReviewAnswerResult.Refused(ReviewRefusal.ReviewNotDue))
        learning.answerRead(dueNow(schoolRecognition))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Checking }
            val next: ReviewUiState.Reviewing = awaitReviewing()
            assertEquals(schoolRecognition.wordId, next.card.wordId)
            assertEquals(ReviewUiState.ReviewStep.Answering, next.step)
        }
        assertEquals(2, learning.readCount)
    }

    @Test
    fun `draws the end when the api answers the last card is not due`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall))
        learning.answerReview(ReviewAnswerResult.Refused(ReviewRefusal.ReviewNotDue))
        learning.answerRead(nothingDueUntil(firstReadAt + 9.minutes))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            runCurrent()
            assertEquals(
                ReviewUiState.NothingDue(dueAt = firstReadAt + 9.minutes, isReviewDue = false, sitting = null),
                expectMostRecentItem(),
            )
        }
    }

    @Test
    fun `tells the player the answer could not reach the api`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall))
        learning.answerReview(ReviewAnswerResult.Unreachable)

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Unreachable }
        }
    }

    @Test
    fun `rereads the reviews instead of resending an answer that could not reach the api`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall, schoolRecognition))
        learning.answerReview(ReviewAnswerResult.Unreachable)
        learning.answerRead(dueNow(schoolRecognition))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Unreachable }
            viewModel.onIntent(ReviewIntent.CheckTapped)
            assertEquals(schoolRecognition.wordId, awaitReviewing().card.wordId)
        }
        assertEquals(1, learning.answers.size)
        assertEquals(2, learning.readCount)
    }

    @Test
    fun `reads the review again on retry after a refusal`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall))
        learning.answerReview(ReviewAnswerResult.Refused(ReviewRefusal.WordNotHeld))
        learning.answerRead(dueNow(schoolRecognition))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it is ReviewUiState.ReviewStep.Refused }
            viewModel.onIntent(ReviewIntent.RetryTapped)
            assertEquals(schoolRecognition.wordId, awaitReviewing().card.wordId)
        }
        assertEquals(2, learning.readCount)
    }

    private fun correctHome(): ReviewVerdict =
        ReviewVerdict.Correct(
            word = "home",
            gloss = "casa",
            dueAt = firstReadAt + 10.minutes,
            retainedLesson = null,
        )

    @Test
    fun `counts a rated card walked when the same card heads the due list again`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall))
        val wrongHome: ReviewVerdict = ReviewVerdict.Wrong(word = "home", gloss = "casa", dueAt = firstReadAt)
        learning.answerReview(ReviewAnswerResult.Answered(wrongHome))
        learning.answerRead(dueNow(homeRecall))

        viewModel.state.test {
            assertEquals(0, awaitReviewing().walked)
            viewModel.onIntent(ReviewIntent.AnswerChanged("house"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it is ReviewUiState.ReviewStep.Wrong }
            viewModel.onIntent(ReviewIntent.NextTapped)
            val next: ReviewUiState.Reviewing = awaitReviewing()
            assertEquals(homeRecall.wordId, next.card.wordId)
            assertEquals(1, next.walked)
        }
    }

    @Test
    fun `keeps the walked count through a read after next`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall, schoolRecognition))
        learning.answerReview(ReviewAnswerResult.Answered(correctHome()))
        learning.answerRead(ReviewsReadResult.Unreachable)
        learning.answerRead(dueNow(schoolRecognition))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("home"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it is ReviewUiState.ReviewStep.Correct }
            viewModel.onIntent(ReviewIntent.NextTapped)
            assertEquals(1, awaitReviewing().walked)
        }
    }

    @Test
    fun `walks nothing on a near miss`() = runTest {
        val learning: FakeLearningRepository = FakeLearningRepository()
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeRecall))
        learning.answerReview(ReviewAnswerResult.Answered(ReviewVerdict.NearMiss))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("hme"))
            viewModel.onIntent(ReviewIntent.CheckTapped)
            assertEquals(0, awaitStep { it == ReviewUiState.ReviewStep.NearMiss }.walked)
        }
    }
}

private val homeHint: ReviewHint = ReviewHint(words = listOf(ReviewHintWord(firstLetter = "h", letterCount = 4)))

private val retainedLessonTwo: RetainedLesson = RetainedLesson(lesson = lessonTwo, words = listOf("coffee", "lunch"))
