package com.emm.mygame.feature.learning.reviews.sentence

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewHint
import com.emm.mygame.core.model.learning.ReviewHintResult
import com.emm.mygame.core.model.learning.ReviewHintWord
import com.emm.mygame.core.model.learning.ReviewRefusal
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.SentenceGrade
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import com.emm.mygame.feature.learning.reviews.awaitReviewing
import com.emm.mygame.feature.learning.reviews.awaitStep
import com.emm.mygame.feature.learning.reviews.dueNow
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.homeRecall
import com.emm.mygame.feature.learning.reviews.openReview
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SentenceRecallViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val close: ReviewVerdict = ReviewVerdict.Close(word = "home", gloss = "casa", dueAt = firstReadAt)

    private val missed: ReviewVerdict = ReviewVerdict.Wrong(word = "home", gloss = "casa", dueAt = firstReadAt)

    private val same: ReviewVerdict =
        ReviewVerdict.Correct(word = "home", gloss = "casa", dueAt = firstReadAt, retainedLesson = null)

    @Test
    fun `opens a sentence recall to be read`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence))

        viewModel.state.test { assertEquals(ReviewUiState.SentenceStage.Reading, awaitReviewing().stage) }
    }

    @Test
    fun `opens a sentence that waits for its grade at its comparison`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence.copy(comparison = homeComparison)))

        viewModel.state.test { assertEquals(comparedStage, awaitReviewing().stage) }
    }

    @Test
    fun `keeps the typed sentence on going back to read and writing again`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence))

        viewModel.state.test {
            awaitReviewing()
            write(viewModel, "When do")
            viewModel.onIntent(ReviewIntent.ReadAgainTapped)
            assertEquals(ReviewUiState.SentenceStage.Reading, awaitReviewing().stage)
            viewModel.onIntent(ReviewIntent.WriteTapped)
            assertEquals("When do", (awaitReviewing().card as ReviewUiState.ReviewCard.Sentence).typed)
        }
        assertEquals(emptyList<FakeLearningRepository.AnswerRequest>(), learning.answers)
    }

    @Test
    fun `sends the sentence exactly as typed`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence))

        viewModel.state.test {
            awaitReviewing()
            write(viewModel, "  when do you go home ")
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Checking }
        }
        assertEquals("  when do you go home ", learning.answers.single().answer)
    }

    @Test
    fun `sends nothing while the sentence is read or its field is empty`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.CheckTapped)
            viewModel.onIntent(ReviewIntent.WriteTapped)
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.CheckTapped)
            expectNoEvents()
        }
        assertEquals(emptyList<FakeLearningRepository.AnswerRequest>(), learning.answers)
    }

    @Test
    fun `sends no sentence of spaces alone`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.WriteTapped)
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.AnswerChanged("   "))
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.CheckTapped)
            expectNoEvents()
        }
        assertEquals(emptyList<FakeLearningRepository.AnswerRequest>(), learning.answers)
    }

    @Test
    fun `draws the comparison the api answers and rates nothing`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence))
        learning.answerReview(ReviewAnswerResult.Answered(ReviewVerdict.Comparison(homeComparison)))

        viewModel.state.test {
            awaitReviewing()
            write(viewModel, TYPED_SENTENCE)
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Checking }
            val compared: ReviewUiState.Reviewing = awaitReviewing()
            assertEquals(comparedStage, compared.stage)
            assertEquals(false, compared.isRated || compared.isBusy)
        }
        assertEquals(1, learning.readCount)
    }

    @Test
    fun `rates the same sentence at once`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence))
        learning.answerReview(ReviewAnswerResult.Answered(same))
        learning.answerRead(dueNow())

        viewModel.state.test {
            awaitReviewing()
            write(viewModel, "When do you go home?")
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it is ReviewUiState.ReviewStep.Correct }
        }
        assertEquals(emptyList<FakeLearningRepository.GradeRequest>(), learning.grades)
    }

    @Test
    fun `sends the grade the learner chose and draws the verdict the api answers`() = runTest {
        val verdicts: Map<SentenceGrade, Pair<ReviewVerdict, ReviewUiState.ReviewStep>> = mapOf(
            SentenceGrade.Close to (close to ReviewUiState.ReviewStep.Close),
            SentenceGrade.Missed to (missed to ReviewUiState.ReviewStep.Wrong(correct = "home")),
        )
        verdicts.forEach { (grade: SentenceGrade, answer: Pair<ReviewVerdict, ReviewUiState.ReviewStep>) ->
            val graded: FakeLearningRepository = FakeLearningRepository()
            val viewModel: ReviewViewModel = openReview(graded)
            graded.answerRead(dueNow(homeSentence.copy(comparison = homeComparison)))
            graded.answerReview(ReviewAnswerResult.Answered(answer.first))
            graded.answerRead(dueNow())

            viewModel.state.test {
                awaitReviewing()
                viewModel.onIntent(ReviewIntent.GradeTapped(grade))
                assertEquals(comparedStage, awaitStep { it == answer.second }.stage)
            }
            assertEquals(listOf(FakeLearningRepository.GradeRequest(homeSentence.wordId, grade)), graded.grades)
        }
    }

    @Test
    fun `a comparison and its grade read no learner while a review is left`() = runTest {
        val learner: FakeLearnerRepository = FakeLearnerRepository()
        val viewModel: ReviewViewModel = openReview(learning, learner = learner)
        learning.answerRead(dueNow(homeSentence, homeRecall))
        learning.answerReview(ReviewAnswerResult.Answered(ReviewVerdict.Comparison(homeComparison)))
        learning.answerReview(ReviewAnswerResult.Answered(close))
        learning.answerRead(dueNow(homeRecall))

        viewModel.state.test {
            awaitReviewing()
            write(viewModel, TYPED_SENTENCE)
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Checking }
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.GradeTapped(SentenceGrade.Close))
            awaitStep { it == ReviewUiState.ReviewStep.Close }
        }
        assertEquals(1, learner.readCount)
    }

    @Test
    fun `sends one grade while the first one waits`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence.copy(comparison = homeComparison)))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.GradeTapped(SentenceGrade.Close))
            viewModel.onIntent(ReviewIntent.GradeTapped(SentenceGrade.Missed))
            awaitStep { it == ReviewUiState.ReviewStep.Checking }
        }
        assertEquals(listOf(SentenceGrade.Close), learning.grades.map(FakeLearningRepository.GradeRequest::grade))
    }

    @Test
    fun `keeps the typed sentence when the answer cannot reach the api and sends it again`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence))
        learning.answerReview(ReviewAnswerResult.Unreachable)

        viewModel.state.test {
            awaitReviewing()
            write(viewModel, TYPED_SENTENCE)
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Unreachable }
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Checking }
        }
        assertEquals(
            listOf(TYPED_SENTENCE, TYPED_SENTENCE),
            learning.answers.map(FakeLearningRepository.AnswerRequest::answer),
        )
    }

    @Test
    fun `reads the comparison that waits on retry after the api refuses a second sentence`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence))
        learning.answerReview(ReviewAnswerResult.Refused(ReviewRefusal.SentenceAwaitingGrade))
        learning.answerRead(dueNow(homeSentence.copy(comparison = homeComparison)))

        viewModel.state.test {
            awaitReviewing()
            write(viewModel, TYPED_SENTENCE)
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Refused(ReviewRefusal.SentenceAwaitingGrade) }
            viewModel.onIntent(ReviewIntent.RetryTapped)
            assertEquals(comparedStage, awaitReviewing().stage)
        }
    }

    @Test
    fun `keeps the hint and the stage when the hint is asked while writing`() = runTest {
        val hint = ReviewHint(words = listOf(ReviewHintWord(firstLetter = "h", letterCount = 4)))
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence))
        learning.answerHint(ReviewHintResult.Hinted(hint))

        viewModel.state.test {
            awaitReviewing()
            write(viewModel, "When do you go ")
            viewModel.onIntent(ReviewIntent.HintTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Hinting }
            val hinted: ReviewUiState.Reviewing = awaitReviewing()
            assertEquals(hint, hinted.card.hint)
            assertEquals(ReviewUiState.SentenceStage.Writing, hinted.stage)
        }
    }

    @Test
    fun `asks no hint once the sentences are compared`() = runTest {
        val viewModel: ReviewViewModel = openReview(learning)
        learning.answerRead(dueNow(homeSentence.copy(comparison = homeComparison)))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.HintTapped)
            expectNoEvents()
        }
        assertEquals(0, learning.hints.size)
    }

    @Test
    fun `stays silent from the reading to the comparison`() = runTest {
        val voice = FakePhoneVoice(canSpeak = true)
        val viewModel: ReviewViewModel = openReview(learning, voice = voice)
        learning.answerRead(dueNow(homeSentence))
        learning.answerReview(ReviewAnswerResult.Answered(ReviewVerdict.Comparison(homeComparison)))

        viewModel.state.test {
            awaitReviewing()
            viewModel.onIntent(ReviewIntent.ListenTapped)
            write(viewModel, TYPED_SENTENCE)
            viewModel.onIntent(ReviewIntent.ListenTapped)
            viewModel.onIntent(ReviewIntent.CheckTapped)
            awaitStep { it == ReviewUiState.ReviewStep.Checking }
            awaitReviewing()
        }
        assertEquals(emptyList<List<String>>(), voice.said)
    }

    private val ReviewUiState.Reviewing.stage: ReviewUiState.SentenceStage
        get() = (card as ReviewUiState.ReviewCard.Sentence).stage

    private suspend fun ReceiveTurbine<ReviewUiState>.write(viewModel: ReviewViewModel, sentence: String) {
        viewModel.onIntent(ReviewIntent.WriteTapped)
        awaitReviewing()
        viewModel.onIntent(ReviewIntent.AnswerChanged(sentence))
        awaitReviewing()
    }
}
