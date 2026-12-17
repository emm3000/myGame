package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.lessons.learnerLessonOf
import com.emm.mygame.feature.lessons.learnerOf
import com.emm.mygame.feature.lessons.secondLesson
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonWordsViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val twoWords: LearnerSnapshot.Lesson = learnerLessonOf(readings = listOf(homeWord, waterWord))

    private val twoWordsLearner: LearnerSnapshot = learnerOf(lessons = listOf(twoWords))

    @Test
    fun `starts at the first word of the lesson`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, twoWordsLearner)

        assertEquals(homeWord, readingOf(viewModel).word)
    }

    @Test
    fun `shows the next word when the player asks for it`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, twoWordsLearner)

        viewModel.onIntent(LessonWordsIntent.NextWordTapped)

        assertEquals(waterWord, readingOf(viewModel).word)
    }

    @Test
    fun `stays on the last word`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, twoWordsLearner)

        repeat(3) { viewModel.onIntent(LessonWordsIntent.NextWordTapped) }

        assertEquals(1, readingOf(viewModel).index)
    }

    @Test
    fun `shows only the words the api still lets the player read`() = runTest {
        val partlyReviewed: LearnerSnapshot.Lesson = learnerLessonOf(wordCount = 2, readings = listOf(waterWord))

        val viewModel: LessonWordsViewModel =
            lessonWordsReadingFrom(learner, learnerOf(lessons = listOf(partlyReviewed)))

        assertEquals(listOf(waterWord), readingOf(viewModel).words)
    }

    @Test
    fun `numbers the lesson by its place in the curriculum`() = runTest {
        val read: LearnerSnapshot = learnerOf(lessons = listOf(learnerLessonOf(id = secondLesson), twoWords))

        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, read)

        assertEquals(2, readingOf(viewModel).number)
    }

    @Test
    fun `carries the lesson's theme`() = runTest {
        val read: LearnerSnapshot =
            learnerOf(lessons = listOf(learnerLessonOf(readings = listOf(homeWord), theme = "Messages to the team")))

        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, read)

        assertEquals("Messages to the team", readingOf(viewModel).theme)
    }

    @Test
    fun `reads the learner once on open`() = runTest {
        lessonWordsReadingFrom(learner, twoWordsLearner)

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `reads nothing more on a return to the screen`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, twoWordsLearner)

        viewModel.onIntent(LessonWordsIntent.ScreenHidden)
        viewModel.onIntent(LessonWordsIntent.ScreenShown)
        runCurrent()

        assertEquals(1, learner.readCount)
    }

    @Test
    fun `has nothing to read when no word of the lesson can be read`() = runTest {
        val read: LearnerSnapshot = learnerOf(lessons = listOf(learnerLessonOf(readings = emptyList())))

        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, read)

        assertTrue(viewModel.state.value is LessonWordsUiState.NothingToRead)
    }

    @Test
    fun `has nothing to read in a lesson the learner does not hold`() = runTest {
        val read: LearnerSnapshot =
            learnerOf(lessons = listOf(learnerLessonOf(id = secondLesson, readings = listOf(homeWord))))

        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, read)

        assertTrue(viewModel.state.value is LessonWordsUiState.NothingToRead)
    }

    @Test
    fun `waits for the tap after a failed learner read`() = runTest {
        learner.answerRead(LearnerReadResult.Unreachable)

        val viewModel: LessonWordsViewModel = lessonWordsViewModelOf(learner)
        runCurrent()

        assertEquals(LessonWordsUiState.Failed, viewModel.state.value)
    }

    @Test
    fun `reads again from the retry`() = runTest {
        learner.answerRead(LearnerReadResult.Unreachable)
        val viewModel: LessonWordsViewModel = lessonWordsViewModelOf(learner)
        runCurrent()
        learner.answerRead(LearnerReadResult.Read(twoWordsLearner))

        viewModel.onIntent(LessonWordsIntent.RetryTapped)
        runCurrent()

        assertEquals(homeWord, readingOf(viewModel).word)
    }

    @Test
    fun `sends no write while the player reads`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, twoWordsLearner)

        viewModel.onIntent(LessonWordsIntent.NextWordTapped)
        runCurrent()

        assertEquals(0, learner.lessonStarts.size)
    }
}
