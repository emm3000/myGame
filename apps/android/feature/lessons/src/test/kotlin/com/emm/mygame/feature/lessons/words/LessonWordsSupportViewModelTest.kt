package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.lessons.learnerLessonOf
import com.emm.mygame.feature.lessons.learnerOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class LessonWordsSupportViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val supportedWords: LearnerSnapshot.Lesson =
        learnerLessonOf(readings = listOf(drinkWaterWord(aguaOnTap), homeWord))

    private val supported: LearnerSnapshot = learnerOf(lessons = listOf(supportedWords))

    @Test
    fun `opens the support of the tapped frame word`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, supported)

        viewModel.onIntent(LessonWordsIntent.SupportTapped(LessonWordsUiState.ShownSupport.Frame(spanIndex = 1)))

        assertEquals(beberOnTap, readingOf(viewModel).openSupport)
    }

    @Test
    fun `opens the support of the word itself`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, supported)

        viewModel.onIntent(LessonWordsIntent.SupportTapped(LessonWordsUiState.ShownSupport.Word))

        assertEquals(aguaOnTap, readingOf(viewModel).openSupport)
    }

    @Test
    fun `closes the shown support on a second tap of its word`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, supported)

        repeat(2) { viewModel.onIntent(LessonWordsIntent.SupportTapped(LessonWordsUiState.ShownSupport.Word)) }

        assertNull(readingOf(viewModel).openSupport)
    }

    @Test
    fun `moves the shown support to the next word tapped`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, supported)

        viewModel.onIntent(LessonWordsIntent.SupportTapped(LessonWordsUiState.ShownSupport.Word))
        viewModel.onIntent(LessonWordsIntent.SupportTapped(LessonWordsUiState.ShownSupport.Frame(spanIndex = 1)))

        assertEquals(beberOnTap, readingOf(viewModel).openSupport)
    }

    @Test
    fun `hides the shown support on the next word`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, supported)

        viewModel.onIntent(LessonWordsIntent.SupportTapped(LessonWordsUiState.ShownSupport.Word))
        viewModel.onIntent(LessonWordsIntent.NextWordTapped)

        assertNull(readingOf(viewModel).shownSupport)
    }

    @Test
    fun `opens no support line for a word whose support is shown beside it`() = runTest {
        val homeOnly: LearnerSnapshot = learnerOf(lessons = listOf(learnerLessonOf(readings = listOf(homeWord))))
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, homeOnly)

        viewModel.onIntent(LessonWordsIntent.SupportTapped(LessonWordsUiState.ShownSupport.Word))

        assertNull(readingOf(viewModel).openSupport)
    }
}
