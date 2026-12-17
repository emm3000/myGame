package com.emm.mygame.feature.lessons.text

import com.emm.mygame.core.model.learning.texts.TextResult
import com.emm.mygame.core.testing.FakeTextRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.ui.ReadingSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class LessonsTextViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val texts: FakeTextRepository = FakeTextRepository()

    @Test
    fun `draws the text opened from the lessons`() = runTest {
        val viewModel: LessonsTextViewModel = lessonsTextReadingFrom(texts, courseText)

        assertEquals(LessonsTextUiState.Reading(courseText, tapped = null, open = null), viewModel.state.value)
    }

    @Test
    fun `draws the text as not open while the stage has not reached it`() = runTest {
        texts.answerText(TextResult.NotOpen)

        val viewModel: LessonsTextViewModel = lessonsTextViewModelOf(texts)

        assertEquals(LessonsTextUiState.NotOpen, viewModel.state.value)
    }

    @Test
    fun `draws the error when the api cannot be reached`() = runTest {
        texts.answerText(TextResult.Unreachable)

        val viewModel: LessonsTextViewModel = lessonsTextViewModelOf(texts)

        assertEquals(LessonsTextUiState.Failed, viewModel.state.value)
    }

    @Test
    fun `asks for the text the route names`() = runTest {
        lessonsTextReadingFrom(texts, courseText)

        assertEquals(listOf(courseTextId), texts.reads)
    }

    @Test
    fun `reads the text again on retry`() = runTest {
        texts.answerText(TextResult.Unreachable)
        val viewModel: LessonsTextViewModel = lessonsTextViewModelOf(texts)
        texts.answerText(TextResult.Read(courseText))

        viewModel.onIntent(LessonsTextIntent.RetryTapped)
        runCurrent()

        assertEquals(LessonsTextUiState.Reading(courseText, tapped = null, open = null), viewModel.state.value)
    }

    @Test
    fun `reads nothing on retry while the text is drawn`() = runTest {
        val viewModel: LessonsTextViewModel = lessonsTextReadingFrom(texts, courseText)

        viewModel.onIntent(LessonsTextIntent.RetryTapped)
        runCurrent()

        assertEquals(1, texts.reads.size)
    }

    @Test
    fun `opens the support of the tapped word`() = runTest {
        val viewModel: LessonsTextViewModel = lessonsTextReadingFrom(texts, courseText)

        viewModel.onIntent(LessonsTextIntent.WordTapped(houseTap))

        assertEquals(houseOnTap, (viewModel.state.value as LessonsTextUiState.Reading).openSupport)
    }

    @Test
    fun `closes the support on a second tap of its word`() = runTest {
        val viewModel: LessonsTextViewModel = lessonsTextReadingFrom(texts, courseText)

        repeat(2) { viewModel.onIntent(LessonsTextIntent.WordTapped(houseTap)) }

        assertNull((viewModel.state.value as LessonsTextUiState.Reading).openSupport)
    }

    @Test
    fun `opens no support for a word glossed beside it`() = runTest {
        val viewModel: LessonsTextViewModel = lessonsTextReadingFrom(texts, courseText)

        viewModel.onIntent(LessonsTextIntent.WordTapped(ReadingSpan(sentence = 0, span = 1)))

        assertNull((viewModel.state.value as LessonsTextUiState.Reading).openSupport)
    }

    @Test
    fun `sends no request when a word is tapped`() = runTest {
        val viewModel: LessonsTextViewModel = lessonsTextReadingFrom(texts, courseText)

        viewModel.onIntent(LessonsTextIntent.WordTapped(houseTap))
        runCurrent()

        assertEquals(1, texts.reads.size)
    }

    @Test
    fun `ignores a tap before the text is drawn`() = runTest {
        texts.answerText(TextResult.Unreachable)
        val viewModel: LessonsTextViewModel = lessonsTextViewModelOf(texts)

        viewModel.onIntent(LessonsTextIntent.WordTapped(houseTap))

        assertEquals(LessonsTextUiState.Failed, viewModel.state.value)
    }
}
