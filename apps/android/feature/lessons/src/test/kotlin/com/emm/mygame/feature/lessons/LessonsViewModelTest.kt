package com.emm.mygame.feature.lessons

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LessonsViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    @Test
    fun `a start shows the lesson's words to read at once`() = runTest {
        val viewModel: LessonsViewModel = lessonsReadingFrom(learner, learnerOf())
        learner.answerStart(LessonStartResult.Started(learnerOf(lessons = listOf(learnerLessonOf(isStudied = true)))))

        viewModel.effects.test {
            viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))

            assertEquals(LessonsEffect.LessonStarted(firstLesson), awaitItem())
        }
    }

    @Test
    fun `a start the learner left Home during opens nothing, even answered after their return`() = runTest {
        val viewModel: LessonsViewModel = lessonsReadingFrom(learner, learnerOf())
        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        viewModel.onIntent(LessonsIntent.ScreenHidden)
        viewModel.onIntent(LessonsIntent.ScreenLeft)
        viewModel.onIntent(LessonsIntent.ScreenShown)

        learner.answerStart(LessonStartResult.Started(learnerOf(lessons = listOf(learnerLessonOf(isStudied = true)))))
        runCurrent()

        viewModel.effects.test { expectNoEvents() }
    }

    @Test
    fun `a refused start shows its refusal`() = runTest {
        val viewModel: LessonsViewModel = lessonsReadingFrom(learner, learnerOf())
        learner.answerStart(LessonStartResult.LessonAlreadyStudied)

        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(
            LessonsUiState.LessonRequestStatus.Refused(firstLesson, LessonsUiState.StartRefusal.LessonAlreadyStudied),
            contentOf(viewModel).start,
        )
    }

    private fun TestScope.lessonsReading(read: LearnerSnapshot): LessonsViewModel = lessonsReadingFrom(learner, read)

    @Test
    fun `starts lesson 1 from the lessons`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())
        learner.answerStart(LessonStartResult.Started(learnerOf()))

        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(listOf(firstLesson), learner.lessonStarts)
    }

    @Test
    fun `waits for the answer of a start`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())

        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(LessonsUiState.LessonRequestStatus.Waiting, contentOf(viewModel).start)
    }

    @Test
    fun `asks again after a refused start`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())
        learner.answerStart(LessonStartResult.LessonAlreadyStudied)
        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()

        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(2, learner.lessonStarts.size)
    }
}
