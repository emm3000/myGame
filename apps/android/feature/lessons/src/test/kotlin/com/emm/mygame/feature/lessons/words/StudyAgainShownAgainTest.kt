package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.model.learning.lessons.LessonReadingResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLessonReadingRepository
import com.emm.mygame.core.testing.FakeSentenceFeedbackRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.lessons.words.aloud.OwnSentence
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StudyAgainShownAgainTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val readings: FakeLessonReadingRepository = FakeLessonReadingRepository()

    private val feedback: FakeSentenceFeedbackRepository = FakeSentenceFeedbackRepository()

    private fun TestScope.studyingAgain(): LessonWordsViewModel {
        readings.answerLesson(lessonAnswerOf(homeWord, waterWord, farmWord))
        val viewModel: LessonWordsViewModel = lessonWordsViewModelOf(
            FakeLearnerRepository(),
            feedback = feedback,
            visit = studyAgain,
            readings = readings,
        )
        runCurrent()
        return viewModel
    }

    private fun TestScope.sayingOutLoud(): LessonWordsViewModel {
        val viewModel: LessonWordsViewModel = studyingAgain()
        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.NextWordTapped)
        tap(viewModel, LessonWordsIntent.OutLoudTapped, LessonWordsIntent.NextWordTapped, LessonWordsIntent.SaidTapped)
        return viewModel
    }

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    private fun TestScope.showAgain(viewModel: LessonWordsViewModel) {
        tap(viewModel, LessonWordsIntent.ScreenHidden)
        tap(viewModel, LessonWordsIntent.ScreenShown)
    }

    private fun TestScope.returnTo(viewModel: LessonWordsViewModel, answer: LessonReadingResult) {
        showAgain(viewModel)
        readings.answerLesson(answer)
        runCurrent()
    }

    private fun wordsOf(viewModel: LessonWordsViewModel): List<LearnerSnapshot.WordReading> =
        (viewModel.state.value as LessonWordsUiState.Open).words

    @Test
    fun `the first part shown again draws no word until the answer`() = runTest {
        val viewModel: LessonWordsViewModel = studyingAgain()

        showAgain(viewModel)

        assertEquals(LessonWordsUiState.Loading, viewModel.state.value)
    }

    @Test
    fun `Out loud shown again draws no word until the answer`() = runTest {
        val viewModel: LessonWordsViewModel = sayingOutLoud()

        showAgain(viewModel)

        assertEquals(LessonWordsUiState.Loading, viewModel.state.value)
    }

    @Test
    fun `the first part shown again goes on at the word it was left on, without one that came due`() = runTest {
        val viewModel: LessonWordsViewModel = studyingAgain()
        tap(viewModel, LessonWordsIntent.NextWordTapped)

        returnTo(viewModel, lessonAnswerOf(waterWord, farmWord, keptCount = 1))

        assertEquals(waterWord to listOf(waterWord, farmWord), readingOf(viewModel).word to wordsOf(viewModel))
    }

    @Test
    fun `Out loud shown again goes on at the sentence it was left on, without a word that came due`() = runTest {
        val viewModel: LessonWordsViewModel = sayingOutLoud()

        returnTo(viewModel, lessonAnswerOf(waterWord, farmWord, keptCount = 1))

        val resumed: LessonWordsUiState.OutLoud = outLoudOf(viewModel)
        assertEquals(
            Triple(waterWord, true, listOf(waterWord, farmWord)),
            Triple(resumed.word, resumed.isSaid, resumed.words),
        )
    }

    @Test
    fun `Out loud left on a word that came due goes on at the next one, its sentence hidden`() = runTest {
        val viewModel: LessonWordsViewModel = sayingOutLoud()

        returnTo(viewModel, lessonAnswerOf(homeWord, farmWord, keptCount = 1))

        val resumed: LessonWordsUiState.OutLoud = outLoudOf(viewModel)
        assertEquals(farmWord to false, resumed.word to resumed.isSentenceShown)
    }

    @Test
    fun `a lesson shown again with every word come due says that they are kept`() = runTest {
        val viewModel: LessonWordsViewModel = sayingOutLoud()

        returnTo(viewModel, lessonAnswerOf(keptCount = 3))

        assertEquals(
            LessonWordsUiState.EveryWordKept(number = studyAgain.number, theme = studyAgain.theme),
            viewModel.state.value,
        )
    }

    @Test
    fun `an own sentence being written is still there when Out loud is shown again`() = runTest {
        val viewModel: LessonWordsViewModel = sayingOutLoud()
        tap(viewModel, LessonWordsIntent.OwnSentenceOpened, LessonWordsIntent.OwnSentenceChanged("I drink cold"))

        returnTo(viewModel, lessonAnswerOf(homeWord, waterWord, farmWord))

        assertEquals(
            OwnSentence("I drink cold", OwnSentence.Check.Unasked) to 2,
            outLoudOf(viewModel).ownSentence to readings.reads.size,
        )
    }

    @Test
    fun `an own sentence answered while the lesson is read again draws its answer`() = runTest {
        val viewModel: LessonWordsViewModel = sayingOutLoud()
        tap(viewModel, LessonWordsIntent.OwnSentenceOpened, LessonWordsIntent.OwnSentenceChanged("I drink cold water."))
        tap(viewModel, LessonWordsIntent.CheckSentenceTapped)
        showAgain(viewModel)
        feedback.answer(SentenceFeedbackResult.Natural)
        runCurrent()

        readings.answerLesson(lessonAnswerOf(homeWord, waterWord, farmWord))
        runCurrent()

        assertEquals(
            OwnSentence.Check.Answered(SentenceFeedbackResult.Natural, answeredAt = null) to 2,
            outLoudOf(viewModel).ownSentence?.check to readings.reads.size,
        )
    }
}
