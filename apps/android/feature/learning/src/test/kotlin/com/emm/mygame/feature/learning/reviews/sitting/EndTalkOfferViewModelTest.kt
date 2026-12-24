package com.emm.mygame.feature.learning.reviews.sitting

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.DueReviews
import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.ReviewsReadResult
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.reviewsStepOf
import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewEffect
import com.emm.mygame.feature.learning.reviews.ReviewIntent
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
import kotlin.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EndTalkOfferViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()

    private val talks: FakeFinishedTalks = FakeFinishedTalks()

    private val lessonOne: DealtReviews = DealtReviews.OfLesson(LessonId("lesson-1"))

    private val nextDueAt: Instant = firstReadAt + 9.minutes

    private val toStudyTwo: LearnerReadResult = learnerAt(LearnerNextStep.LessonToStudy(lessonTwo))

    private fun learnerAt(step: LearnerNextStep, nextDueAt: Instant? = this.nextDueAt): LearnerReadResult {
        val read: LearnerReadResult = learnerReading(lessonOf("lesson-1"), lessonOf("lesson-2"), nextStep = step)
        return LearnerReadResult.Read((read as LearnerReadResult.Read).learner.copy(nextDueAt = nextDueAt))
    }

    private fun TestScope.endedOn(
        learnerSent: LearnerReadResult?,
        verdict: ReviewVerdict = hadHome,
        dealt: DealtReviews = DealtReviews.AllDue,
    ): ReviewViewModel {
        learner.answerRead(toStudyTwo)
        learnerSent?.let(learner::answerRead)
        learning.answerRead(dueNow(homeRecall))
        val viewModel: ReviewViewModel =
            openReview(learning, learner = learner, dealt = dealt, words = words, talks = talks)
        answer(learning, viewModel, verdict, reread = nothingDueUntil(nextDueAt))
        return viewModel
    }

    @Test
    fun `an end with every word had and no review due offers a talk beside the lesson to study`() = runTest {
        assertTrue("no talk is offered", endedOn(toStudyTwo).end().isTalkOffered)
    }

    @Test
    fun `an end with every lesson studied offers a talk beside Go home`() = runTest {
        assertTrue("no talk is offered", endedOn(learnerAt(LearnerNextStep.CaughtUp(text = null))).end().isTalkOffered)
    }

    @Test
    fun `the end of a lesson's own reviews offers a talk too`() = runTest {
        assertTrue("no talk is offered", endedOn(toStudyTwo, dealt = lessonOne).end().isTalkOffered)
    }

    @Test
    fun `an end with a word missed offers no talk`() = runTest {
        assertFalse("a talk is offered", endedOn(toStudyTwo, verdict = missedHome).end().isTalkOffered)
    }

    @Test
    fun `an end with no review answered offers no talk`() = runTest {
        learner.answerRead(toStudyTwo)
        learning.answerRead(nothingDueUntil(nextDueAt))

        val viewModel: ReviewViewModel = openReview(learning, learner = learner, words = words)
        runCurrent()

        assertFalse("a talk is offered", viewModel.end().isTalkOffered)
    }

    @Test
    fun `an end offers no talk while the learner is read`() = runTest {
        assertFalse("a talk is offered", endedOn(learnerSent = null).end().isTalkOffered)
    }

    @Test
    fun `an end offers no talk when the learner read is lost`() = runTest {
        assertFalse("a talk is offered", endedOn(LearnerReadResult.Unreachable).end().isTalkOffered)
    }

    @Test
    fun `the end of a lesson's reviews offers no talk when another lesson's review is due`() = runTest {
        val viewModel: ReviewViewModel = endedOn(learnerAt(reviewsStepOf(count = 3)), dealt = lessonOne)

        assertFalse("a talk is offered", viewModel.end().isTalkOffered)
    }

    @Test
    fun `a word that comes due takes the talk away`() = runTest {
        val viewModel: ReviewViewModel = endedOn(toStudyTwo)
        learning.answerRead(dueNow(homeRecall))

        advanceTimeBy(9.minutes + 1.seconds)

        assertEquals(true to false, viewModel.end().isReviewDue to viewModel.end().isTalkOffered)
    }

    @Test
    fun `another lesson's word that comes due takes the talk away from the end of a lesson's reviews`() = runTest {
        val viewModel: ReviewViewModel = endedOn(toStudyTwo, dealt = lessonOne)
        val noneOfLessonOne: DueReviews =
            DueReviews(listOf(coffeeRecall), readFirst = emptyList(), nextDueAt + 9.minutes, readAt = nextDueAt)
        learning.answerRead(ReviewsReadResult.Read(noneOfLessonOne))

        advanceTimeBy(9.minutes + 1.seconds)

        assertFalse("a talk is offered", viewModel.end().isTalkOffered)
    }

    @Test
    fun `a talk opened from the end starts the 30 days at the phone's instant`() = runTest {
        val viewModel: ReviewViewModel = endedOn(toStudyTwo)

        viewModel.effects.test {
            viewModel.onIntent(ReviewIntent.TalkTapped)

            assertEquals(ReviewEffect.TalkOpened, awaitItem())
        }
        assertEquals(listOf(firstReadAt), talks.periodStarts)
    }

    @Test
    fun `an end that only offers a talk starts no 30 days`() = runTest {
        endedOn(toStudyTwo)

        assertEquals(emptyList<Instant>(), talks.periodStarts)
    }

    @Test
    fun `a tap on the talk after a word came due opens none`() = runTest {
        val viewModel: ReviewViewModel = endedOn(toStudyTwo)
        learning.answerRead(dueNow(coffeeRecall))
        advanceTimeBy(9.minutes + 1.seconds)

        viewModel.effects.test {
            viewModel.onIntent(ReviewIntent.TalkTapped)

            expectNoEvents()
        }
    }
}
