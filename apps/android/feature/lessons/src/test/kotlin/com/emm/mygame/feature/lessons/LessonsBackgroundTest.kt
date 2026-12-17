package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.LessonId
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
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

class LessonsBackgroundTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val twoLessons: LearnerSnapshot =
        learnerOf(lessons = listOf(learnerLessonOf(), learnerLessonOf(id = secondLesson)))

    private fun TestScope.lessonsReading(read: LearnerSnapshot): LessonsViewModel = lessonsReadingFrom(learner, read)

    private fun lessonsOf(viewModel: LessonsViewModel): List<LessonId> =
        contentOf(viewModel).lessons.map { card: LessonsUiState.LessonCard -> card.lesson }

    @Test
    fun `stops the loop on background`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf(nextDueAt = readInstant + 10.seconds))

        viewModel.onIntent(LessonsIntent.ScreenHidden)
        advanceTimeBy(5.minutes)
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `stops repainting on background`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf(nextDueAt = readInstant + 30.seconds))

        viewModel.onIntent(LessonsIntent.ScreenHidden)
        advanceTimeBy(10.seconds)
        runCurrent()

        val reviews: LessonsUiState.ReviewsLine.NoneDue =
            contentOf(viewModel).reviews as LessonsUiState.ReviewsLine.NoneDue
        assertEquals(30.seconds, reviews.nextReview?.remaining)
    }

    @Test
    fun `reads the learner once on return from the background`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())
        viewModel.onIntent(LessonsIntent.ScreenHidden)
        learner.answerRead(LearnerReadResult.Read(twoLessons))

        viewModel.onIntent(LessonsIntent.ScreenShown)
        runCurrent()

        assertEquals(listOf(firstLesson, secondLesson), lessonsOf(viewModel))
    }

    @Test
    fun `reads nothing more on the first shown intent`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())

        viewModel.onIntent(LessonsIntent.ScreenShown)
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `keeps the last content when the read on return fails`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(twoLessons)
        viewModel.onIntent(LessonsIntent.ScreenHidden)
        learner.answerRead(LearnerReadResult.Unreachable)

        viewModel.onIntent(LessonsIntent.ScreenShown)
        runCurrent()

        assertEquals(listOf(firstLesson, secondLesson), lessonsOf(viewModel))
    }

    @Test
    fun `retries a failed read on return after the minute when no countdown comes sooner`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())
        viewModel.onIntent(LessonsIntent.ScreenHidden)
        learner.answerRead(LearnerReadResult.Unreachable)
        viewModel.onIntent(LessonsIntent.ScreenShown)
        runCurrent()
        learner.answerRead(LearnerReadResult.Read(learnerOf(readAt = readInstant + 1.minutes)))

        advanceTimeBy(59.seconds)
        runCurrent()
        val readsBeforeTheMinute: Int = learner.readCount
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(listOf(2, 3), listOf(readsBeforeTheMinute, learner.readCount))
    }

    @Test
    fun `reads from loading when the first read was hidden before its answer`() = runTest {
        val viewModel: LessonsViewModel = lessonsViewModelOf(learner)
        runCurrent()
        viewModel.onIntent(LessonsIntent.ScreenHidden)
        learner.answerRead(LearnerReadResult.Read(learnerOf()))

        viewModel.onIntent(LessonsIntent.ScreenShown)
        runCurrent()

        assertEquals(2, learner.readCount)
    }

    @Test
    fun `reads again on return to a failed first read`() = runTest {
        learner.answerRead(LearnerReadResult.Unreachable)
        val viewModel: LessonsViewModel = lessonsViewModelOf(learner)
        runCurrent()
        viewModel.onIntent(LessonsIntent.ScreenHidden)

        viewModel.onIntent(LessonsIntent.ScreenShown)
        runCurrent()

        assertEquals(2, learner.readCount)
    }

    @Test
    fun `keeps the loop stopped when a start answers while hidden`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())
        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()
        viewModel.onIntent(LessonsIntent.ScreenHidden)
        learner.answerStart(LessonStartResult.Started(learnerOf(nextDueAt = readInstant + 10.seconds)))
        runCurrent()

        advanceTimeBy(5.minutes)
        runCurrent()

        assertEquals(1, learner.readCount)
    }
}
