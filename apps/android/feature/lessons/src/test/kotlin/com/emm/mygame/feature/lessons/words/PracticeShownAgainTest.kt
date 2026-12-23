package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PracticeShownAgainTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private fun TestScope.practicing(
        vararg practiced: LearnerSnapshot.WordReading,
        visit: LessonVisit = LessonVisit.Practice,
    ): LessonWordsViewModel {
        words.answerWords(sending(*practiced))
        val viewModel: LessonWordsViewModel =
            lessonWordsViewModelOf(FakeLearnerRepository(), visit = visit, words = words, voice = voice)
        runCurrent()
        return viewModel
    }

    private fun sending(vararg sent: LearnerSnapshot.WordReading): LearnerWordsResult =
        wordsToWorkOnOf(*sent.map { reading: LearnerSnapshot.WordReading -> learnerWordOf(reading) }.toTypedArray())

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    private fun TestScope.showAgain(viewModel: LessonWordsViewModel) {
        tap(viewModel, LessonWordsIntent.ScreenHidden)
        tap(viewModel, LessonWordsIntent.ScreenShown)
    }

    private fun wordsDrawn(viewModel: LessonWordsViewModel): List<String> =
        (viewModel.state.value as? LessonWordsUiState.Open)?.words.orEmpty().map(LearnerSnapshot.WordReading::word)

    private fun TestScope.wordsDrawnOnReturn(
        viewModel: LessonWordsViewModel,
        answer: LearnerWordsResult,
    ): List<List<String>> {
        showAgain(viewModel)
        val whileReading: List<String> = wordsDrawn(viewModel)
        words.answerWords(answer)
        runCurrent()
        return listOf(whileReading, wordsDrawn(viewModel))
    }

    @Test
    fun `a practice shown again after a word came due draws no part of that word`() = runTest {
        val viewModel: LessonWordsViewModel = practicing(homeWord, waterWord)

        val drawn: List<List<String>> = wordsDrawnOnReturn(viewModel, sending(waterWord))

        assertEquals(listOf(emptyList(), listOf("water")), drawn)
    }

    @Test
    fun `a practice of missed words shown again after one came due draws no part of that word`() = runTest {
        val missed = LessonVisit.PracticeMissed(words = listOf(homeWord.id, waterWord.id))
        val viewModel: LessonWordsViewModel = practicing(homeWord, waterWord, visit = missed)

        val drawn: List<List<String>> = wordsDrawnOnReturn(viewModel, sending(waterWord))

        assertEquals(listOf(emptyList(), listOf("water")), drawn)
    }

    private fun placeOf(viewModel: LessonWordsViewModel): Pair<String, Boolean> =
        outLoudOf(viewModel).let { shown: LessonWordsUiState.OutLoud -> shown.word.word to shown.isSentenceShown }

    @Test
    fun `a practice shown again goes on at the sentence it was left on`() = runTest {
        val viewModel: LessonWordsViewModel = practicing(homeWord, waterWord, farmWord)
        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.SaidTapped)
        words.answerWords(sending(homeWord, waterWord, farmWord))

        showAgain(viewModel)

        assertEquals("water" to true, placeOf(viewModel))
    }

    @Test
    fun `a practice left on a word that came due goes on at the next one, its sentence hidden`() = runTest {
        val viewModel: LessonWordsViewModel = practicing(homeWord, waterWord, farmWord)
        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.SaidTapped)
        words.answerWords(sending(homeWord, farmWord))

        showAgain(viewModel)

        assertEquals("farm" to false, placeOf(viewModel))
    }

    @Test
    fun `a practice left on its last word goes back to the word before when that last one came due`() = runTest {
        val viewModel: LessonWordsViewModel = practicing(homeWord, waterWord, farmWord)
        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.NextWordTapped)
        words.answerWords(sending(homeWord, waterWord))

        showAgain(viewModel)

        assertEquals("water" to false, placeOf(viewModel))
    }

    @Test
    fun `a practice shown again keeps the switch of a learner who cannot talk now`() = runTest {
        val viewModel: LessonWordsViewModel = practicing(homeWord, waterWord)
        tap(viewModel, LessonWordsIntent.QuietSwitched(isQuiet = true))
        words.answerWords(sending(homeWord, waterWord))

        showAgain(viewModel)

        assertEquals(true, outLoudOf(viewModel).isQuiet)
    }

    @Test
    fun `a practice whose words cannot be read again says so, and its retry goes on where it was left`() = runTest {
        val viewModel: LessonWordsViewModel = practicing(homeWord, waterWord)
        tap(viewModel, LessonWordsIntent.NextWordTapped)
        words.answerWords(LearnerWordsResult.Unreachable)
        showAgain(viewModel)
        val failed: LessonWordsUiState = viewModel.state.value
        words.answerWords(sending(homeWord, waterWord))

        tap(viewModel, LessonWordsIntent.RetryTapped)

        assertEquals(LessonWordsUiState.Failed to "water", failed to placeOf(viewModel).first)
    }

    @Test
    fun `the sentence of a practice shown again can be heard`() = runTest {
        val viewModel: LessonWordsViewModel = practicing(homeWord)
        tap(viewModel, LessonWordsIntent.SaidTapped)
        words.answerWords(sending(homeWord))
        showAgain(viewModel)

        tap(viewModel, LessonWordsIntent.SaidTapped, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(listOf("This is my home.")), voice.said)
    }

    @Test
    fun `a practice hidden before its words are read again reads them once more when shown`() = runTest {
        val viewModel: LessonWordsViewModel = practicing(homeWord, waterWord)
        showAgain(viewModel)
        tap(viewModel, LessonWordsIntent.ScreenHidden)
        words.answerWords(sending(homeWord, waterWord))
        runCurrent()

        val drawn: List<List<String>> = wordsDrawnOnReturn(viewModel, sending(waterWord))

        assertEquals(listOf(emptyList(), listOf("water")), drawn)
    }
}
