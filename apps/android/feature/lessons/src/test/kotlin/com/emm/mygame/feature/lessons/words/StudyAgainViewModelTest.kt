package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.lessons.LessonReading
import com.emm.mygame.core.model.learning.lessons.LessonReadingResult
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLessonReadingRepository
import com.emm.mygame.core.testing.FakeSentenceFeedbackRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.lessons.firstLesson
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StudyAgainViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val readings: FakeLessonReadingRepository = FakeLessonReadingRepository()

    private val feedback: FakeSentenceFeedbackRepository = FakeSentenceFeedbackRepository()

    private fun TestScope.studyingAgain(answer: LessonReadingResult): LessonWordsViewModel {
        readings.answerLesson(answer)
        val viewModel: LessonWordsViewModel =
            lessonWordsViewModelOf(learner, feedback = feedback, visit = studyAgain, readings = readings)
        runCurrent()
        return viewModel
    }

    private fun answerOf(vararg words: LearnerSnapshot.WordReading, keptCount: Int = 0): LessonReadingResult =
        LessonReadingResult.Read(LessonReading(words = words.toList(), keptCount = keptCount))

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    private fun readingShown(viewModel: LessonWordsViewModel): LessonWordsUiState.Reading? =
        viewModel.state.value as? LessonWordsUiState.Reading

    private fun requests(): Map<String, Int> = mapOf(
        "lesson reads" to readings.reads.size,
        "learner reads" to learner.readCount,
        "lesson starts" to learner.lessonStarts.size,
        "sentence checks" to feedback.checks.size,
    )

    @Test
    fun `studying again opens at the first word the api shows, under the lesson's number and theme`() = runTest {
        val shown: LessonWordsUiState.Reading? = readingShown(studyingAgain(answerOf(homeWord, waterWord)))

        assertEquals(
            listOf(homeWord, studyAgain.number, studyAgain.theme),
            listOf(shown?.word, shown?.number, shown?.theme),
        )
    }

    @Test
    fun `the lesson carries how many words are kept for their review`() = runTest {
        val viewModel: LessonWordsViewModel = studyingAgain(answerOf(homeWord, keptCount = 4))

        assertEquals(4, readingShown(viewModel)?.keptCount)
    }

    @Test
    fun `a lesson with every word kept opens no word`() = runTest {
        val viewModel: LessonWordsViewModel = studyingAgain(answerOf(keptCount = 5))

        assertEquals(
            LessonWordsUiState.EveryWordKept(number = studyAgain.number, theme = studyAgain.theme),
            viewModel.state.value,
        )
    }

    @Test
    fun `a lesson the curriculum lacks has nothing to read`() = runTest {
        val viewModel: LessonWordsViewModel = studyingAgain(LessonReadingResult.LessonNotFound)

        assertEquals(LessonWordsUiState.NothingToRead, viewModel.state.value)
    }

    @Test
    fun `a failed read of a lesson waits for the retry, which reads it again`() = runTest {
        val viewModel: LessonWordsViewModel = studyingAgain(LessonReadingResult.Unreachable)
        val failed: LessonWordsUiState = viewModel.state.value
        readings.answerLesson(answerOf(homeWord))

        tap(viewModel, LessonWordsIntent.RetryTapped)

        assertEquals(
            listOf(LessonWordsUiState.Failed, homeWord, listOf(firstLesson, firstLesson)),
            listOf(failed, readingShown(viewModel)?.word, readings.reads),
        )
    }

    @Test
    fun `studying again sends its one read, and no other request but an own sentence's`() = runTest {
        val viewModel: LessonWordsViewModel = studyingAgain(answerOf(homeWord, waterWord))

        tap(viewModel, LessonWordsIntent.ListenTapped, LessonWordsIntent.NextWordTapped)
        tap(viewModel, LessonWordsIntent.OutLoudTapped, LessonWordsIntent.SaidTapped, LessonWordsIntent.ListenTapped)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)
        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.QuietSwitched(isQuiet = true))
        tap(viewModel, LessonWordsIntent.ScreenHidden, LessonWordsIntent.ScreenShown)
        val requestsWithoutSentence: Map<String, Int> = requests()
        tap(viewModel, LessonWordsIntent.OwnSentenceOpened, LessonWordsIntent.OwnSentenceChanged("I drink cold water."))
        tap(viewModel, LessonWordsIntent.CheckSentenceTapped)

        assertEquals(
            listOf(oneLessonRead, oneLessonRead + ("sentence checks" to 1)),
            listOf(requestsWithoutSentence, requests()),
        )
    }

    private companion object {
        val oneLessonRead: Map<String, Int> =
            mapOf("lesson reads" to 1, "learner reads" to 0, "lesson starts" to 0, "sentence checks" to 0)
    }
}
