package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.placement.PlacementBand
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LessonsReadTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val twoLessons: LearnerSnapshot =
        learnerOf(lessons = listOf(learnerLessonOf(), learnerLessonOf(id = secondLesson)))

    private fun TestScope.lessonsReading(read: LearnerSnapshot): LessonsViewModel = lessonsReadingFrom(learner, read)

    private fun TestScope.lessonsFailingFirst(): LessonsViewModel {
        learner.answerRead(LearnerReadResult.Unreachable)
        val viewModel: LessonsViewModel = lessonsViewModelOf(learner)
        runCurrent()
        return viewModel
    }

    @Test
    fun `draws loading until the learner answers`() = runTest {
        val viewModel: LessonsViewModel = lessonsViewModelOf(learner)
        runCurrent()

        assertEquals(LessonsUiState.Loading, viewModel.state.value)
    }

    @Test
    fun `draws the failed read with its retry`() = runTest {
        val viewModel: LessonsViewModel = lessonsFailingFirst()

        assertEquals(LessonsUiState.Failed, viewModel.state.value)
    }

    @Test
    fun `reads again a minute after a failed first read`() = runTest {
        lessonsFailingFirst()

        advanceTimeBy(1.minutes)
        runCurrent()

        assertEquals(2, learner.readCount)
    }

    @Test
    fun `draws the lessons once a retried first read answers`() = runTest {
        val viewModel: LessonsViewModel = lessonsFailingFirst()
        learner.answerRead(LearnerReadResult.Read(twoLessons))

        advanceTimeBy(1.minutes)
        runCurrent()

        assertEquals(2, contentOf(viewModel).lessons.size)
    }

    @Test
    fun `reads again on a retry`() = runTest {
        val viewModel: LessonsViewModel = lessonsFailingFirst()
        learner.answerRead(LearnerReadResult.Read(twoLessons))

        viewModel.onIntent(LessonsIntent.RetryTapped)
        runCurrent()

        assertEquals(2, contentOf(viewModel).lessons.size)
    }

    @Test
    fun `reads once on a double retry tap`() = runTest {
        val viewModel: LessonsViewModel = lessonsFailingFirst()

        viewModel.onIntent(LessonsIntent.RetryTapped)
        viewModel.onIntent(LessonsIntent.RetryTapped)
        runCurrent()

        assertEquals(2, learner.readCount)
    }

    @Test
    fun `carries the held words of each started band`() = runTest {
        val firstBand: LearnerSnapshot.BandLine = LearnerSnapshot.BandLine(PlacementBand.First, count = 12, total = 875)
        val viewModel: LessonsViewModel = lessonsReading(learnerOf(bandLines = listOf(firstBand)))

        assertEquals(listOf(firstBand), contentOf(viewModel).bandLines)
    }

    @Test
    fun `reads the learner at nextDueAt`() = runTest {
        lessonsReading(learnerOf(nextDueAt = readInstant + 5.minutes))

        advanceTimeBy(5.minutes)
        runCurrent()

        assertEquals(2, learner.readCount)
    }

    @Test
    fun `reads nothing before nextDueAt`() = runTest {
        lessonsReading(learnerOf(nextDueAt = readInstant + 5.minutes))

        advanceTimeBy(5.minutes - 1.seconds)
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `ignores a due instant already past in the answer of a read`() = runTest {
        lessonsReading(learnerOf(nextDueAt = readInstant - 1.minutes))

        advanceTimeBy(5.minutes)
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `reads again a minute after a failed read`() = runTest {
        lessonsReading(learnerOf(nextDueAt = readInstant + 10.seconds))
        learner.answerRead(LearnerReadResult.Unreachable)
        advanceTimeBy(10.seconds)
        runCurrent()
        learner.answerRead(LearnerReadResult.Unreachable)

        advanceTimeBy(60.seconds)
        runCurrent()

        assertEquals(3, learner.readCount)
    }

    @Test
    fun `counts the next review down between reads`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf(nextDueAt = readInstant + 30.minutes))

        advanceTimeBy(10.minutes)
        runCurrent()

        val reviews: LessonsUiState.ReviewsLine.NoneDue =
            contentOf(viewModel).reviews as LessonsUiState.ReviewsLine.NoneDue
        assertEquals(20.minutes, reviews.nextReview?.remaining)
    }

    @Test
    fun `projects the next review from the server's instant on a skewed device`() = runTest {
        learner.answerRead(LearnerReadResult.Read(learnerOf(nextDueAt = readInstant + 30.minutes)))
        val viewModel: LessonsViewModel = lessonsViewModelOf(learner, start = readInstant + 2.minutes)
        runCurrent()

        val reviews: LessonsUiState.ReviewsLine.NoneDue =
            contentOf(viewModel).reviews as LessonsUiState.ReviewsLine.NoneDue
        assertEquals(30.minutes, reviews.nextReview?.remaining)
    }
}
