package com.emm.mygame.feature.school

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

class SchoolBackgroundTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val twoLessons: LearnerSnapshot =
        learnerOf(lessons = listOf(learnerLessonOf(), learnerLessonOf(id = secondLesson)))

    private fun TestScope.schoolReading(read: LearnerSnapshot): SchoolViewModel = schoolReadingFrom(learner, read)

    private fun lessonsOf(viewModel: SchoolViewModel): List<LessonId> =
        contentOf(viewModel).lessons.map { card: SchoolUiState.LessonCard -> card.lesson }

    @Test
    fun `stops the loop on background`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf(nextDueAt = readInstant + 10.seconds))

        viewModel.onIntent(SchoolIntent.ScreenHidden)
        advanceTimeBy(5.minutes)
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `stops repainting on background`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf(nextDueAt = readInstant + 30.seconds))

        viewModel.onIntent(SchoolIntent.ScreenHidden)
        advanceTimeBy(10.seconds)
        runCurrent()

        val reviews: SchoolUiState.ReviewsLine.NoneDue =
            contentOf(viewModel).reviews as SchoolUiState.ReviewsLine.NoneDue
        assertEquals(30.seconds, reviews.nextReview?.remaining)
    }

    @Test
    fun `reads the learner once on return from the background`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())
        viewModel.onIntent(SchoolIntent.ScreenHidden)
        learner.answerRead(LearnerReadResult.Read(twoLessons))

        viewModel.onIntent(SchoolIntent.ScreenShown)
        runCurrent()

        assertEquals(listOf(firstLesson, secondLesson), lessonsOf(viewModel))
    }

    @Test
    fun `reads nothing more on the first shown intent`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())

        viewModel.onIntent(SchoolIntent.ScreenShown)
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `keeps the last content when the read on return fails`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(twoLessons)
        viewModel.onIntent(SchoolIntent.ScreenHidden)
        learner.answerRead(LearnerReadResult.Unreachable)

        viewModel.onIntent(SchoolIntent.ScreenShown)
        runCurrent()

        assertEquals(listOf(firstLesson, secondLesson), lessonsOf(viewModel))
    }

    @Test
    fun `retries a failed read on return after the minute when no countdown comes sooner`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())
        viewModel.onIntent(SchoolIntent.ScreenHidden)
        learner.answerRead(LearnerReadResult.Unreachable)
        viewModel.onIntent(SchoolIntent.ScreenShown)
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
        val viewModel: SchoolViewModel = schoolViewModelOf(learner)
        runCurrent()
        viewModel.onIntent(SchoolIntent.ScreenHidden)
        learner.answerRead(LearnerReadResult.Read(learnerOf()))

        viewModel.onIntent(SchoolIntent.ScreenShown)
        runCurrent()

        assertEquals(2, learner.readCount)
    }

    @Test
    fun `reads again on return to a failed first read`() = runTest {
        learner.answerRead(LearnerReadResult.Unreachable)
        val viewModel: SchoolViewModel = schoolViewModelOf(learner)
        runCurrent()
        viewModel.onIntent(SchoolIntent.ScreenHidden)

        viewModel.onIntent(SchoolIntent.ScreenShown)
        runCurrent()

        assertEquals(2, learner.readCount)
    }

    @Test
    fun `keeps the loop stopped when a start answers while hidden`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())
        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()
        viewModel.onIntent(SchoolIntent.ScreenHidden)
        learner.answerStart(LessonStartResult.Started(learnerOf(nextDueAt = readInstant + 10.seconds)))
        runCurrent()

        advanceTimeBy(5.minutes)
        runCurrent()

        assertEquals(1, learner.readCount)
    }
}
