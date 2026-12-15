package com.emm.mygame.feature.school

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.overview.LessonStartResult
import com.emm.mygame.core.model.learning.overview.PathCounts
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

class SchoolViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    @Test
    fun `a learner with no town sees the lessons`() = runTest {
        val viewModel: SchoolViewModel = schoolReadingFrom(
            learner,
            learnerOf(lessons = listOf(learnerLessonOf(), learnerLessonOf(id = secondLesson))),
        )

        assertEquals(listOf(firstLesson, secondLesson), contentOf(viewModel).lessons.map { card -> card.lesson })
    }

    @Test
    fun `a start shows the lesson's words to read at once`() = runTest {
        val viewModel: SchoolViewModel = schoolReadingFrom(learner, learnerOf())
        learner.answerStart(LessonStartResult.Started(learnerOf(lessons = listOf(learnerLessonOf(isStudied = true)))))

        viewModel.effects.test {
            viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))

            assertEquals(SchoolEffect.LessonStarted(firstLesson), awaitItem())
        }
    }

    @Test
    fun `a refused start shows its refusal`() = runTest {
        val viewModel: SchoolViewModel = schoolReadingFrom(learner, learnerOf())
        learner.answerStart(LessonStartResult.LessonAlreadyStudied)

        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(
            SchoolUiState.LessonRequestStatus.Refused(firstLesson, SchoolUiState.StartRefusal.LessonAlreadyStudied),
            contentOf(viewModel).start,
        )
    }

    private val twoLessons: List<LearnerSnapshot.Lesson> = listOf(learnerLessonOf(), learnerLessonOf(id = secondLesson))

    private fun TestScope.schoolReading(read: LearnerSnapshot): SchoolViewModel = schoolReadingFrom(learner, read)

    @Test
    fun `offers lesson 1 ready to start`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())

        assertEquals(
            SchoolUiState.LessonCard(
                lesson = firstLesson,
                number = 1,
                theme = "A day at work",
                wordCount = 5,
                path = PathCounts(held = 0, read = 0, reviewed = 0, learned = 0),
                isStudied = false,
            ),
            contentOf(viewModel).lessons.single(),
        )
    }

    @Test
    fun `starts lesson 1 from the school`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())
        learner.answerStart(LessonStartResult.Started(learnerOf()))

        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(listOf(firstLesson), learner.lessonStarts)
    }

    @Test
    fun `waits for the answer of a start`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())

        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(SchoolUiState.LessonRequestStatus.Waiting, contentOf(viewModel).start)
    }

    @Test
    fun `asks again after a refused start`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf())
        learner.answerStart(LessonStartResult.LessonAlreadyStudied)
        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()

        viewModel.onIntent(SchoolIntent.StudyTapped(firstLesson))
        runCurrent()

        assertEquals(2, learner.lessonStarts.size)
    }

    @Test
    fun `marks a studied lesson`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf(lessons = listOf(learnerLessonOf(isStudied = true))))

        assertEquals(true, contentOf(viewModel).lessons.single().isStudied)
    }

    @Test
    fun `numbers each lesson by its place in the list`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf(lessons = twoLessons))

        assertEquals(2, contentOf(viewModel).lessons[1].number)
    }

    @Test
    fun `selects the lesson the player tapped`() = runTest {
        val viewModel: SchoolViewModel = schoolReading(learnerOf(lessons = twoLessons))

        viewModel.onIntent(SchoolIntent.LessonSelected(secondLesson))

        assertEquals(secondLesson, contentOf(viewModel).shown?.lesson)
    }

    @Test
    fun `keeps the selected lesson through the next read`() = runTest {
        val viewModel: SchoolViewModel =
            schoolReading(learnerOf(lessons = twoLessons, nextDueAt = readInstant + 10.seconds))
        viewModel.onIntent(SchoolIntent.LessonSelected(secondLesson))
        learner.answerRead(LearnerReadResult.Read(learnerOf(lessons = twoLessons, readAt = readInstant + 10.seconds)))

        advanceTimeBy(11.seconds)
        runCurrent()

        assertEquals(secondLesson, contentOf(viewModel).shown?.lesson)
    }

    @Test
    fun `falls back to the next open lesson once the selected one is studied`() = runTest {
        val viewModel: SchoolViewModel =
            schoolReading(learnerOf(lessons = twoLessons, nextDueAt = readInstant + 10.seconds))
        viewModel.onIntent(SchoolIntent.LessonSelected(secondLesson))
        learner.answerRead(
            LearnerReadResult.Read(
                learnerOf(
                    lessons = listOf(learnerLessonOf(), learnerLessonOf(id = secondLesson, isStudied = true)),
                    readAt = readInstant + 10.seconds,
                ),
            ),
        )

        advanceTimeBy(11.seconds)
        runCurrent()

        assertEquals(firstLesson, contentOf(viewModel).shown?.lesson)
    }
}
