package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLessonReadingRepository
import com.emm.mygame.core.testing.FakeSentenceFeedbackRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PracticeViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val readings: FakeLessonReadingRepository = FakeLessonReadingRepository()

    private val words: FakeLearnerWordsRepository = FakeLearnerWordsRepository()

    private val feedback: FakeSentenceFeedbackRepository = FakeSentenceFeedbackRepository()

    private fun TestScope.practicing(answer: LearnerWordsResult): LessonWordsViewModel {
        words.answerWords(answer)
        val viewModel: LessonWordsViewModel = lessonWordsViewModelOf(
            learner,
            feedback = feedback,
            visit = LessonVisit.Practice,
            readings = readings,
            words = words,
        )
        runCurrent()
        return viewModel
    }

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    private fun shownWord(viewModel: LessonWordsViewModel): LearnerSnapshot.WordReading? =
        (viewModel.state.value as? LessonWordsUiState.OutLoud)?.word

    private fun requests(): Map<String, Int> = mapOf(
        "words reads" to words.readCount,
        "learner reads" to learner.readCount,
        "lesson reads" to readings.reads.size,
        "lesson starts" to learner.lessonStarts.size,
        "sentence checks" to feedback.checks.size,
    )

    @Test
    fun `the practice opens Out loud over the words to work on, in the api's order, and no other word`() = runTest {
        val notMissed: List<LearnerWords.Word> = listOf(learnerWordOf(farmWord))
        val viewModel: LessonWordsViewModel =
            practicing(wordsToWorkOnOf(learnerWordOf(waterWord), learnerWordOf(homeWord), others = notMissed))

        assertEquals(
            listOf(waterWord, homeWord),
            (viewModel.state.value as? LessonWordsUiState.OutLoud)?.words,
        )
    }

    @Test
    fun `the first sentence of the practice waits to be said`() = runTest {
        val viewModel: LessonWordsViewModel = practicing(wordsToWorkOnOf(learnerWordOf(homeWord)))

        assertEquals(false, (viewModel.state.value as? LessonWordsUiState.OutLoud)?.isSentenceShown)
    }

    @Test
    fun `a meaning in English stays in English in the practice`() = runTest {
        val definition = LearnerWords.Meaning("the place where you live", WordSupport.Language.English)
        val viewModel: LessonWordsViewModel = practicing(wordsToWorkOnOf(learnerWordOf(homeWord, definition)))

        assertEquals(
            WordSupport(WordSupport.Shown.Beside, "the place where you live", WordSupport.Language.English),
            shownWord(viewModel)?.support,
        )
    }

    @Test
    fun `the practice sends nothing but its read`() = runTest {
        val viewModel: LessonWordsViewModel =
            practicing(wordsToWorkOnOf(learnerWordOf(homeWord), learnerWordOf(waterWord)))

        tap(viewModel, LessonWordsIntent.SaidTapped, LessonWordsIntent.ListenTapped)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)
        tap(viewModel, LessonWordsIntent.OwnSentenceOpened, LessonWordsIntent.OwnSentenceChanged("I go home now."))
        tap(viewModel, LessonWordsIntent.CheckSentenceTapped)
        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.QuietSwitched(isQuiet = true))
        tap(viewModel, LessonWordsIntent.ScreenHidden, LessonWordsIntent.ScreenShown)

        assertEquals(waterWord to oneWordsRead, shownWord(viewModel) to requests())
    }

    @Test
    fun `with every word kept since the list was drawn, the practice says how many are kept`() = runTest {
        val viewModel: LessonWordsViewModel = practicing(wordsToWorkOnOf(keptCount = 2))

        assertEquals(LessonWordsUiState.NothingToPractice(keptCount = 2), viewModel.state.value)
    }

    @Test
    fun `a failed read of the words waits for the retry, which reads them again`() = runTest {
        val viewModel: LessonWordsViewModel = practicing(LearnerWordsResult.Unreachable)
        val failed: LessonWordsUiState = viewModel.state.value
        words.answerWords(wordsToWorkOnOf(learnerWordOf(homeWord)))

        tap(viewModel, LessonWordsIntent.RetryTapped)

        assertEquals(
            listOf(LessonWordsUiState.Failed, homeWord, 2),
            listOf(failed, shownWord(viewModel), words.readCount),
        )
    }

    private companion object {
        val oneWordsRead: Map<String, Int> = mapOf(
            "words reads" to 1,
            "learner reads" to 0,
            "lesson reads" to 0,
            "lesson starts" to 0,
            "sentence checks" to 0,
        )
    }
}
