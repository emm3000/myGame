package com.emm.mygame.feature.lessons

import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LessonsRequestAnswersTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val dueInTenSeconds: LearnerSnapshot = learnerOf(nextDueAt = readInstant + 10.seconds)

    private val firstLessonStudied: LearnerSnapshot = learnerOf(
        lessons = listOf(learnerLessonOf(isStudied = true)),
        nextStep = LearnerNextStep.CaughtUp(text = null),
    )

    private fun TestScope.lessonsReading(read: LearnerSnapshot): LessonsViewModel = lessonsReadingFrom(learner, read)

    @Test
    fun `starts a lesson by the id the player tapped`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())
        learner.answerStart(LessonStartResult.Started(learnerOf()))

        viewModel.onIntent(LessonsIntent.StudyTapped(secondLesson))
        runCurrent()

        assertEquals(listOf(secondLesson), learner.lessonStarts)
    }

    @Test
    fun `starts a lesson once on a double tap`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())

        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(1, learner.lessonStarts.size)
    }

    @Test
    fun `keeps a start's outage beside the lesson that asked`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())
        learner.answerStart(LessonStartResult.Unreachable)

        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(LessonsUiState.LessonRequestStatus.Unreachable(firstLesson), contentOf(viewModel).start)
    }

    @Test
    fun `keeps a start refused as not found beside the lesson that asked`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())
        learner.answerStart(LessonStartResult.LessonNotFound)

        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(
            LessonsUiState.LessonRequestStatus.Refused(firstLesson, LessonsUiState.StartRefusal.LessonNotFound),
            contentOf(viewModel).start,
        )
    }

    @Test
    fun `clears a refusal at the next read`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(dueInTenSeconds)
        learner.answerStart(LessonStartResult.Unreachable)
        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()
        learner.answerRead(LearnerReadResult.Read(learnerOf(readAt = readInstant + 10.seconds)))

        advanceTimeBy(10.seconds)
        runCurrent()

        assertEquals(LessonsUiState.LessonRequestStatus.Idle, contentOf(viewModel).start)
    }

    @Test
    fun `keeps a start waiting through a read`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(dueInTenSeconds)
        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        learner.answerRead(LearnerReadResult.Read(learnerOf(readAt = readInstant + 10.seconds)))

        advanceTimeBy(10.seconds)
        runCurrent()

        assertEquals(LessonsUiState.LessonRequestStatus.Waiting, contentOf(viewModel).start)
    }

    @Test
    fun `clears the wait once a start answers`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())
        learner.answerStart(LessonStartResult.Started(learnerOf(lessons = listOf(learnerLessonOf(isStudied = true)))))

        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(LessonsUiState.LessonRequestStatus.Idle, contentOf(viewModel).start)
    }

    @Test
    fun `draws the learner a start answers`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())
        learner.answerStart(LessonStartResult.Started(firstLessonStudied))

        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(1, contentOf(viewModel).openPath.studiedCount)
    }

    @Test
    fun `reads at the next due review a start answers with`() = runTest {
        val viewModel: LessonsViewModel = lessonsReading(learnerOf())
        learner.answerStart(LessonStartResult.Started(dueInTenSeconds))
        viewModel.onIntent(LessonsIntent.StudyTapped(firstLesson))
        runCurrent()

        advanceTimeBy(10.seconds)
        runCurrent()

        assertEquals(2, learner.readCount)
    }
}
