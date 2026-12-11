package com.emm.mygame.feature.school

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

class SchoolRequestAnswersTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val dueInTenSeconds: LearnerSnapshot = learnerOf(nextDueAt = readInstant + 10.seconds)

    private fun TestScope.schoolReading(read: LearnerSnapshot): SchoolViewModel = schoolReadingFrom(learner, read)

    @Test
    fun `starts a lesson by the id the player tapped`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())
        learner.answerStart(LessonStartResult.Started(learnerOf()))

        viewModel.onIntent(SchoolIntent.StudyTapped(secondLesson))
        runCurrent()

        assertEquals(listOf(secondLesson), learner.lessonStarts)
    }

    @Test
    fun `starts a lesson once on a double tap`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())

        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(1, learner.lessonStarts.size)
    }

    @Test
    fun `keeps a start's outage beside the lesson that asked`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())
        learner.answerStart(LessonStartResult.Unreachable)

        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(SchoolUiState.LessonRequestStatus.Unreachable(firstLesson), contentOf(viewModel).start)
    }

    @Test
    fun `keeps a start refused as not found beside the lesson that asked`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())
        learner.answerStart(LessonStartResult.LessonNotFound)

        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(
            SchoolUiState.LessonRequestStatus.Refused(firstLesson, SchoolUiState.StartRefusal.LessonNotFound),
            contentOf(viewModel).start,
        )
    }

    @Test
    fun `clears a refusal at the next read`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(dueInTenSeconds)
        learner.answerStart(LessonStartResult.Unreachable)
        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()
        learner.answerRead(LearnerReadResult.Read(learnerOf(readAt = readInstant + 10.seconds)))

        advanceTimeBy(10.seconds)
        runCurrent()

        assertEquals(SchoolUiState.LessonRequestStatus.Idle, contentOf(viewModel).start)
    }

    @Test
    fun `keeps a start waiting through a read`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(dueInTenSeconds)
        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        learner.answerRead(LearnerReadResult.Read(learnerOf(readAt = readInstant + 10.seconds)))

        advanceTimeBy(10.seconds)
        runCurrent()

        assertEquals(SchoolUiState.LessonRequestStatus.Waiting, contentOf(viewModel).start)
    }

    @Test
    fun `clears the wait once a start answers`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())
        learner.answerStart(LessonStartResult.Started(learnerOf(lessons = listOf(learnerLessonOf(isStudied = true)))))

        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(SchoolUiState.LessonRequestStatus.Idle, contentOf(viewModel).start)
    }

    @Test
    fun `draws the learner a start answers`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())
        learner.answerStart(LessonStartResult.Started(learnerOf(lessons = listOf(learnerLessonOf(isStudied = true)))))

        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(listOf(true), contentOf(viewModel).lessons.map(SchoolUiState.LessonCard::isStudied))
    }

    @Test
    fun `reads at the next due review a start answers with`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())
        learner.answerStart(LessonStartResult.Started(dueInTenSeconds))
        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()

        advanceTimeBy(10.seconds)
        runCurrent()

        assertEquals(2, learner.readCount)
    }
}
